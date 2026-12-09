# PocketTube Roadmap

What is planned next, newest decisions included. `docs/mobile-port/ROADMAP.md` is the old
upstream plan and is kept as history only.

## Next (2.x)

| Item | Notes |
| :--- | :--- |
| **Mini player swipe: only outward and down close it** | Done on `main` for the next version: swiping back across the screen (toward the opposite side of where the card is docked) no longer dismisses - it drags the card to another corner again. Swiping away from the docked edge and swiping down still close. Decided 2026-12-09. |
| **Finish the Watch later wiring** | The foundation (LocalWatchLater, LocalPlaylists, WatchLaterTab, CardButtons, TabOrder, the Watch later mark API) is ported and compiles on branch `port/watch-later`; the screens still have to use it (~78 call sites in 7 files). Unlocks the Watch later tab, playlist sort and tab reordering after it. |
| **MediaServiceCore upstream merge** | 137 upstream SmartTube commits (SABR, PoToken, nsig, live). The first attempt produced 115 conflicts concentrated there and was reverted: it needs its own pass with device testing before it ships. `binolus/MediaServiceCore` is ready for it. |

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

- Package, app id and signing key of its own (`io.github.binolus.pockettube`), in-app update feed, GitHub release pipeline (v1.18.0, v2.0.0).
- The bug-fix batch and features ported from the ReTube fork (Stats, download folder/Share sheet/SponsorBlock cuts/metadata, backup restore, mini player drag, player fixes).
- The 2026-12-09 audit fixes (empty-list crash guards, Stats writes off the player thread, thread-safe Watch later marks on the branch, preference names).
- SharedModules updated from upstream SmartTube.