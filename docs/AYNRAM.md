# Prepare and wake AynRamScript

Tandem can notify [AynRamScript 9.3](https://github.com/asa07-salihg/AynRamScript/releases/tag/9.3) when a game starts. This optional integration is off by default. It needs a handheld with **Run script as Root** and the primary Android user. Preparation takes place on the handheld, works offline and does not run any script.

## Prepare a separate copy

1. Extract the official 9.3 package for your device (8 GB, 12 GB, 16 GB or auto) to a local folder. If you have a watchlist, Tandem reads the comma-separated `APPS` line in `dropcache.conf`. The default is Peanuts Native (`dev.nxnative.android.peanuts`). Other settings are not imported.
2. In **Settings → Play & system → Performance & sleep**, choose **Prepare AynRamScript**. Select the folder containing `dropcache_body.sh`, `dropcache_ctl.sh` and `dropcache_tuning.sh`. Tandem checks their SHA-256 digests against the supported release. Keep the original files.
3. Review the generated files in internal storage under **Download/Tandem-AynRam**. The three launchers use only the generated runtime at that location. Preparing the same copy again verifies it. If the files differ, stop the previous session and move the old output folder aside before retrying.

## Run a session

Root scripts have full device privileges. Use only files you trust. The official and prepared copies share the device's running worker. Stop any existing session and disable its autostart before switching copies.

1. In the handheld's settings, use **Run script as Root** with `Basic.sh` or `Plus.sh` from the prepared folder. On the Duo this is under **Handheld Settings → Advanced**. Check `runtime/dropcache_status.txt` for the mode and watched apps.
2. In Tandem, set **Wake AynRamScript** to match the active mode. Start a watched game. A wake prompts an app check. The script decides whether to clear cache based on memory pressure and its own thresholds.
3. To finish, close the game and let Plus restore memory if applicable. Run `Stop.sh` through the same handheld settings and check the status file. Choosing **Off** in Tandem only stops launch signals.

**Basic** can reclaim system-wide file cache. **Plus** can also move RAM on supported devices, which can affect standby power. In a Peanuts Native launch test on an 8 GB Retroid Pocket Duo all 64 blocks were already online in Normal. Plus moved none. Start with Basic on this device.

## How the integration works

After a successful explicit launch, Tandem closes a zero-byte file in its own files directory. Basic uses `.aynram-wake` and Plus uses `.aynram-wake-plus`. Each listener ignores the other mode. No game name or path is sent. Resumes, failed launches and Android's app chooser skip the signal.

The local worker adds an inotifyd listener for the Tandem package that prepared it. It can interrupt the worker's 30-second idle sleep and retry briefly while the game process starts. The marker is never executed or read. The worker keeps its normal polling interval during games and preserves the Plus restore deadline when a game is outside the watchlist.

The prepared controller uses a separate name so the original launchers do not discover it. The prepared copy skips boot configuration, menus and notifications. The external script remains a separate project. Tandem does not download, update or publish changes to it.
