# Graph Report - HimeEve  (2026-12-30)

## Corpus Check
- 96 files · ~0 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 1670 nodes · 6183 edges · 76 communities (32 shown, 44 thin omitted)
- Extraction: 96% EXTRACTED · 4% INFERRED · 0% AMBIGUOUS · INFERRED: 248 edges (avg confidence: 0.79)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- Community 0
- Community 1
- Community 3
- Community 4
- Community 5
- Community 6
- Community 8
- Community 9
- Community 10
- Community 11
- Community 12
- Community 13
- Community 14
- Community 15
- Community 16
- Community 17
- Community 18
- Community 19
- Community 20
- Community 21
- Community 22
- Community 23
- Community 24
- Community 25
- Community 26
- Community 28
- Community 29
- Community 30
- Community 31
- Community 32
- Community 33
- Community 34
- Community 36
- Community 37
- Community 38
- Community 39
- Community 40
- Community 41
- Community 42
- Community 43
- Community 44
- Community 45
- Community 46
- Community 47
- Community 48
- Community 49
- Community 50
- Community 51
- Community 52
- Community 53
- Community 54
- Community 55
- Community 56
- Community 58
- Community 60
- Community 61
- Community 62
- Community 64
- Community 65
- Community 67
- Community 68
- Community 69
- Community 70
- Community 71
- Community 72

## God Nodes (most connected - your core abstractions)
1. `Movie` - 247 edges
2. `Source` - 104 edges
3. `Genre` - 74 edges
4. `MovieViewModel` - 66 edges
5. `ProviderConfig` - 64 edges
6. `PeopleRepository` - 57 edges
7. `DetailsScreen()` - 51 edges
8. `BaseRepository` - 51 edges
9. `HimeEveDownloadManager` - 46 edges
10. `ProviderRegistry` - 37 edges

## Surprising Connections (you probably didn't know these)
- `openTvDetailsScreen()` --references--> `Movie`  [EXTRACTED]
  app/src/main/java/com/himeeve/app/tv/TvNavigation.kt → app/src/main/java/com/himeeve/app/models/MediaModels.kt
- `CollectionDetailScreen()` --calls--> `openDetails()`  [INFERRED]
  app/src/main/java/com/himeeve/app/navigation/CollectionDetailScreen.kt → app/src/main/java/com/himeeve/app/navigation/HomeScreen.kt
- `DetailsScreen()` --calls--> `openDetails()`  [INFERRED]
  app/src/main/java/com/himeeve/app/navigation/DetailsScreen.kt → app/src/main/java/com/himeeve/app/navigation/HomeScreen.kt
- `DetailsScreen()` --calls--> `ShareCardDialog()`  [INFERRED]
  app/src/main/java/com/himeeve/app/navigation/DetailsScreen.kt → app/src/main/java/com/himeeve/app/navigation/ShareCardDialog.kt
- `navigation()` --calls--> `DetailsScreen()`  [INFERRED]
  app/src/main/java/com/himeeve/app/navigation/NavHost.kt → app/src/main/java/com/himeeve/app/navigation/DetailsScreen.kt

## Import Cycles
- None detected.

## Communities (76 total, 44 thin omitted)

### Community 0 - "Community 0"
Cohesion: 0.06
Nodes (32): ContentType, MOVIES, SERIES, Country, Episode, FilterType, BY_IMDB, BY_YEAR (+24 more)

### Community 1 - "Community 1"
Cohesion: 0.07
Nodes (27): CommentItem, InboxNotification, InboxNotifType, ACCOUNT, ANNOUNCEMENT, COMMENT_LIKE, COMMENT_REPLY, MENTION (+19 more)

### Community 3 - "Community 3"
Cohesion: 0.10
Nodes (10): FilmographyItem, PersonCredit, PersonPageData, PersonProfile, TitleCredits, PeopleRepository, CacheEntry, WikidataSearchMatch (+2 more)

### Community 4 - "Community 4"
Cohesion: 0.08
Nodes (7): HimeEveApplication, ShareCardFormat, LANDSCAPE, PORTRAIT, SQUARE, STORY, ShareCardRenderer

### Community 5 - "Community 5"
Cohesion: 0.05
Nodes (9): SubtitleMode, AUTO, MANUAL, OFF, extractVidPrimeCookieForTv(), formatTvTime(), saveTvSubtitlePrefs(), seekBy() (+1 more)

### Community 8 - "Community 8"
Cohesion: 0.10
Nodes (11): AppSettingsManager, SettingsScreen(), ParsedProviderInput, Entries, Invalid, RemoteManifestUrl, ProviderPasteParser, FallbackOutcome (+3 more)

### Community 9 - "Community 9"
Cohesion: 0.07
Nodes (4): LoginSegmentTab(), rememberHimeEveShimmerBrush(), ShimmerPosterCard(), ShimmerPosterRow()

### Community 10 - "Community 10"
Cohesion: 0.13
Nodes (4): Movie, PeerTubeFederatedAdapter, MovieRepository, ContentDeduplicator

### Community 11 - "Community 11"
Cohesion: 0.09
Nodes (6): BackendCatalogAdapter, CustomJsonProviderAdapter, ProviderAdapter, ProviderConfig, TvMazeTokusatsuAdapter, WikimediaCommonsAdapter

### Community 13 - "Community 13"
Cohesion: 0.15
Nodes (19): action(), CollectionListItem(), EmptyPanel(), LoadingPanel(), TextTvEyebrow(), TextTvSection(), TvChoice(), TvCollectionScreen() (+11 more)

### Community 14 - "Community 14"
Cohesion: 0.11
Nodes (12): bannerscreen(), CollectionDetailScreen(), CollectionMoviePoster(), FloatingBottomNavigation(), MainDestination, navigation(), AnimatedSearchResults(), searchFilterChipColors() (+4 more)

### Community 16 - "Community 16"
Cohesion: 0.11
Nodes (6): HimeEveTvApp(), openTvDetailsScreen(), TvMainShell(), HimeEveTvTheme(), TvMainActivity, HimeEveTheme()

### Community 18 - "Community 18"
Cohesion: 0.28
Nodes (4): EditorialPosterFallback(), HimeEvePoster(), PosterArtworkResolver, ResolvedArtwork

### Community 19 - "Community 19"
Cohesion: 0.21
Nodes (15): ContentTypeOption(), ContentTypeSwitcher(), EmptyCatalog(), FeaturedMovieCard(), HeaderAction(), himeEveFilterChipColors(), HomeEndFooter(), HomeHeader() (+7 more)

### Community 21 - "Community 21"
Cohesion: 0.32
Nodes (3): FirebaseAuthRepository, HimeEveUser, LoginScreen()

### Community 25 - "Community 25"
Cohesion: 0.22
Nodes (3): SubtitleFileSupport, ImportedFont, ImportedSubtitle

### Community 26 - "Community 26"
Cohesion: 0.18
Nodes (3): TvHomeScreen(), RecommendationEngine, MovieViewModel

### Community 30 - "Community 30"
Cohesion: 0.12
Nodes (16): DownloadItem, DownloadStatus, COMPLETED, DOWNLOADING, FAILED, PAUSED, QUEUED, REMOVING (+8 more)

### Community 32 - "Community 32"
Cohesion: 0.18
Nodes (3): CuratedCatalogAdapter, CuratedCatalogItem, CuratedCatalogPayload

### Community 33 - "Community 33"
Cohesion: 0.14
Nodes (7): applyTvSubtitleStyle(), TvDialogChoice(), TvPlayerDialog(), TvPlayerScreen(), Listener, TvPlayerSource, TvTrackOption

### Community 36 - "Community 36"
Cohesion: 0.29
Nodes (3): PlutoVodAdapter, PlutoItemRef, PlutoSession

### Community 37 - "Community 37"
Cohesion: 0.17
Nodes (9): DownloadCard(), DownloadLoadError(), DownloadsScreen(), EmptyDownloadsState(), openDownloadedItem(), openPublicDownload(), performDownloadAction(), StatusIcon() (+1 more)

### Community 43 - "Community 43"
Cohesion: 0.18
Nodes (8): applySubtitleAppearance(), extractVidPrimeCookie(), formatTime(), PlayerControlButton(), PlayerRoundButton(), PlayerScreen(), SubtitleColorOption, SubtitleColorSelector()

### Community 45 - "Community 45"
Cohesion: 0.24
Nodes (3): IptvOrgAdapter, LiveChannelItem, LivePayload

### Community 47 - "Community 47"
Cohesion: 0.23
Nodes (8): sourcesToJson(), EmptyInline(), startDownload(), TvDetailsScreen(), TvEpisodeRow(), TvSectionTitle(), TvSourceRow(), validSources()

### Community 50 - "Community 50"
Cohesion: 0.25
Nodes (5): ProfileGroupCard(), ProfileMenuRow(), ProfileScreen(), ProfileSectionTitle(), WatchHistoryThumbnailCard()

### Community 51 - "Community 51"
Cohesion: 0.33
Nodes (7): ChoiceChip(), createShareUri(), launchInstagramStory(), launchShareSheet(), safeFileName(), saveToGallery(), ShareCardDialog()

### Community 60 - "Community 60"
Cohesion: 0.48
Nodes (5): CollectionCard(), CollectionEmptyState(), WatchlistPoster(), WatchlistScreen(), WatchlistSection()

### Community 64 - "Community 64"
Cohesion: 0.33
Nodes (3): Data, Metadata, MoviesList

### Community 65 - "Community 65"
Cohesion: 0.47
Nodes (3): navigateToPlayer(), openTvPlayer(), EpisodeTrackingLaunch

### Community 69 - "Community 69"
Cohesion: 0.67
Nodes (3): LoginTab, EMAIL, PHONE

### Community 71 - "Community 71"
Cohesion: 0.67
Nodes (3): LibraryTab, COLLECTIONS, WATCHLIST

## Knowledge Gaps
- **35 isolated node(s):** `COMMENT_LIKE`, `COMMENT_REPLY`, `MENTION`, `NEW_FOLLOWER`, `ANNOUNCEMENT` (+30 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 248 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **44 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Movie` connect `Community 10` to `Community 0`, `Community 1`, `Community 2`, `Community 4`, `Community 6`, `Community 7`, `Community 11`, `Community 13`, `Community 14`, `Community 15`, `Community 16`, `Community 17`, `Community 19`, `Community 20`, `Community 23`, `Community 24`, `Community 26`, `Community 27`, `Community 29`, `Community 31`, `Community 32`, `Community 36`, `Community 40`, `Community 41`, `Community 45`, `Community 46`, `Community 47`, `Community 48`, `Community 51`, `Community 52`, `Community 53`, `Community 54`, `Community 58`, `Community 60`, `Community 61`, `Community 65`, `Community 66`?**
  _High betweenness centrality (0.239) - this node is a cross-community bridge._
- **What connects `COMMENT_LIKE`, `COMMENT_REPLY`, `MENTION` to the rest of the system?**
  _35 weakly-connected nodes found - possible missing edges._
- **Should `Community 0` be split into smaller, more focused modules?**
  _Cohesion score 0.06268794818413138 - nodes in this community are weakly interconnected._
- **Why does `Source` connect `Community 0` to `Community 1`, `Community 5`, `Community 6`, `Community 7`, `Community 10`, `Community 11`, `Community 13`, `Community 15`, `Community 17`, `Community 20`, `Community 22`, `Community 23`, `Community 32`, `Community 33`, `Community 36`, `Community 40`, `Community 43`, `Community 45`, `Community 46`, `Community 47`, `Community 48`, `Community 52`, `Community 53`, `Community 58`, `Community 63`, `Community 65`?**
  _High betweenness centrality (0.105) - this node is a cross-community bridge._
- **Should `Community 1` be split into smaller, more focused modules?**
  _Cohesion score 0.07246376811594203 - nodes in this community are weakly interconnected._
- **Why does `PeopleRepository` connect `Community 3` to `Community 0`?**
  _High betweenness centrality (0.091) - this node is a cross-community bridge._
- **Should `Community 2` be split into smaller, more focused modules?**
  _Cohesion score 0.08780903665814152 - nodes in this community are weakly interconnected._