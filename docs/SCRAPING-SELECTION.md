# How the scraper chooses a picture and a text

Which picture or text a game gets depends on the **region** and the **language** in Scrape settings
(**Region & language**), on what each source offers, and on the sources' order. The same rules serve a scrape run, the
"Find art" chooser and the cover and logo searches.

## Two preferences

- **Region**: the USA, Europe, Japan, Brazil or the World. The device's country picks it until the user does
  (`Region.fromLocale`).
- **Language**: the user's pick, then the app's language, then English. A tag with a country (`pt-BR`) is followed
  by its bare language (`pt`), for the sources that do not tell the two apart (`ScrapeLanguages.chain`). A language
  that is not one of `LANGUAGES` is skipped.

## The region chain

`RegionChain.of(region)` lists the regions to take from, best first: the preferred one, then the ones
`Region.nearby` gives. A picture's **region rank** is its place in the chain, 0 being the preferred region.

| Preferred | Chain after it |
|---|---|
| USA, Europe, Japan, World | the World, the USA, Europe, Japan (each once) |
| Brazil | the USA, Europe, the World, Japan |

A picture that says nothing about its region ranks as the chain's *neutral* place: for Brazil, just before Europe;
for the others, with the World. A region the chain does not list ranks after every listed one. The chain is data on
each `Region` (`nearbyCodes`, `neutralBeforeCode`), so a new region is a new row, not new code.

## One ordering engine

`Ranking<T>(criteria…)` sorts by its criteria in turn: the first that tells two items apart decides, lower is better,
equals keep their order. Every choice below is a `Ranking` with its own criteria.

## The rule

1. **Region first, across sources.** A picture of the preferred region from any source beats a picture of a farther
   region, whatever the sources' order.
2. **Language breaks ties** between pictures of the same region that were offered together. A run stops at the first
   picture of the preferred region, so a later source's picture in a better language is not compared. A picture that
   names no language ranks 0 (it fits); one whose language is outside the chain ranks last but is still offered.
3. **The sources' order breaks the rest.**

## Pictures

- **Choosing for a run** (`ArtSearch`): the sources are asked in order for one kind. A picture of region rank 0 is
  taken at once and the sources after it are not asked. Otherwise every source is asked, and the picture with the best
  (region rank, language rank) wins, the earlier source on a tie. A source offers at most its first two pictures, and
  one that does not download passes to the next. Where SteamGridDB is asked first for a kind it covers best (heroes and
  logos of PC and modern consoles, `RunSources.promoted`), its picture is taken as found, whatever its region.
- **Choosing for the chooser** (`Candidate.ordered`): every kind (box, hero, logo, title, gameplay…) is sorted by
  (region rank, language rank) across all sources; a tile shows its region as a note.

What each source does with the two preferences:

| Source | Region | Language |
|---|---|---|
| ScreenScraper | each picture has a region code; order is the chain's codes with its own `ss` (screenshots) before Japan (at the neutral place for Brazil, last when Japan is asked for) | none per picture |
| LaunchBox | each image has region names, mapped by `Region.launchBox` | none per picture |
| libretro-thumbnails | the region tags of the No-Intro name (`(USA, Europe)`, `(Brazil)`), the best tag counts | the language tags (`(En,Fr,Pt-BR)`) |
| SteamGridDB | none: ranks neutral | each picture has a language, matched against the chain |
| iiDB | asked with the vocabulary it accepts (`IidbClient.requestRegion`) | none |
| IGDB | none: ranks neutral | none |

**libretro's names** are ordered by: a beta or prototype last, then the region rank, then the language rank, then
whether the name carries a tag of the ROM's own file name, then fewer tags. The ROM's own region therefore only
chooses between names that are otherwise equal. When thumbnails.libretro.com answers nothing for a system, the same
files are read from the system's repository on GitHub (`LibretroHost`), and the cached listing remembers which host
it came from. GitHub answers 60 listings an hour to one address; once it refuses, it is not asked again for an hour.

## Texts

Only ScreenScraper has descriptions in several languages: it takes the first language of the chain that has a
non-blank text, then the region order picks among that language's entries. A text in none of them is left empty, so
the next source can fill it. LaunchBox and IGDB descriptions are English. Genres follow the same language chain.

## Details already saved

A game keeps the pictures and texts it has. Changing the region or language affects only what is scraped afterwards
(Refresh mode replaces everything except what the user locked or picked).
