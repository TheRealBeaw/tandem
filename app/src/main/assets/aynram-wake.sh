# Tandem launch wake for AynRamScript 9.3. Only the existing idle sleep can be interrupted.
tandem_watch() {
  inotifyd - "$@" 2>/dev/null | while read -r event path name; do
    [ "$event" = w ] && [ "$name" = "$tandem_marker" ] || continue
    # A new process may not be visible yet. Retry only if the worker returned to idle.
    for pause in 0.10 0.35 0.75; do
      sleep "$pause"
      pkill -P "$$" -f '^sleep ([1-9]|[12][0-9]|30)[.]000$' 2>/dev/null || break
      echo "$(stamp) Tandem launch: woke $tandem_mode" >> "$LOG"
    done
  done
}

tandem_start() {
  tandem_pid=
  tandem_due=0
  case "$PLUS" in
    0) tandem_marker=.aynram-wake; tandem_mode=Basic ;;
    1) tandem_marker=.aynram-wake-plus; tandem_mode=Plus ;;
    *) return 0 ;;
  esac
  [ "$IDLE_POLL" = 30 ] && command -v inotifyd >/dev/null 2>&1 || return 0
  set --
  for tandem_dir in /data/user/0/@APPLICATION_ID@/files; do
    [ -d "$tandem_dir" ] && [ ! -L "$tandem_dir" ] && set -- "$@" "$tandem_dir:w"
  done
  [ "$#" -gt 0 ] || return 0
  tandem_watch "$@" &
  tandem_pid=$!
}

# Only idle sleeps carry the .000 suffix. Leave active checks and Plus operations alone.
tandem_idle() {
  if [ -z "$tandem_pid" ]; then nap "$IDLE_POLL"; return; fi
  tandem_due=$((SECONDS + IDLE_POLL))
  nap "$IDLE_POLL.000"
}

# Plus counts idle ticks to restore memory. If no watched app appeared, finish the
# interrupted interval before advancing those counters. Another launch may wake it.
tandem_pending() {
  [ "$PLUS" = 1 ] && [ "$tandem_due" -gt 0 ] || return 1
  tandem_left=$((tandem_due - SECONDS))
  [ "$tandem_left" -gt 0 ] || return 1
  nap "$tandem_left.000"
  return 0
}

tandem_stop() {
  if [ -n "$tandem_pid" ]; then
    pkill -P "$tandem_pid" 2>/dev/null
    kill "$tandem_pid" 2>/dev/null
    tandem_pid=
  fi
}
