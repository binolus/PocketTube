# PocketTube Roadmap

Current release: **v2.4.2 (2026-12-28)**. What is planned next, newest decisions
included. `docs/mobile-port/ROADMAP.md` is the old upstream plan and is kept as
history only.

## Next (2.x)

| Item | Notes |
| :--- | :--- |
| **Finish the Watch later wiring** | The foundation (LocalWatchLater, LocalPlaylists, WatchLaterTab, CardButtons, TabOrder, the Watch later mark API) is ported and compiles on branch `port/watch-later` (tip `7c1864d4`, 2026-12-10; `main` is 63 commits ahead, the branch has no commits of its own left unmerged). The screens still have to use it (~78 call sites in 7 files). Unlocks the Watch later tab, playlist sort and tab reordering after it. |
| **MediaServiceCore upstream merge** | Done in part: upstream NewTube 1.17.2 merged into the `binolus/MediaServiceCore` fork and shipped in v2.4.0 (2026-12-20). The remaining upstream divergence (SABR/PoToken/nsig/live rounds beyond 1.17.2) still needs its own pass with device testing before it ships. |

## Later

| Item | Notes |
| :--- | :--- |
| Watch later tab, snackbar and thumbnail button | Needs the Watch later wiring above. |
| Reorder bottom-bar tabs, choose the start tab | Same dependency; from the ReTube fork. |
| Playlist sort button (YouTube's own orders) | Same dependency. |
| Downloads: WebM 1440p/4K | Needs the DownloadPicker port; the WebM commit conflicts heavily. |
| Test builds screen | Needs CI that builds per PR. |
| More translations | The `values-*` structure is ready; see TRANSLATING.md. |
| Distribution beyond GitHub Releases | IzzyOnDroid / F-Droid, only if wanted. |

## Done

- **Mini player swipe: only outward and down close it** (shipped v2.0.0, decided 2026-12-09): swiping back across the screen (toward the opposite side of where the card is docked) drags the card to another corner instead of dismissing it. Swiping away from the docked edge and swiping down still close.
- Package, app id and signing key of its own (`io.github.binolus.pockettube`), in-app update feed, GitHub release pipeline (v1.18.0, v2.0.0).
- The bug-fix batch and features ported from the ReTube fork (Stats, download folder/Share sheet/SponsorBlock cuts/metadata, backup restore, mini player drag, player fixes).
- The 2026-12-09 audit fixes (empty-list crash guards, Stats writes off the player thread, thread-safe Watch later marks on the branch, preference names).
- SharedModules updated from upstream SmartTube.