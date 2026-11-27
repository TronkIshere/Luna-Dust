# OQ-05 — Canto I distribution

Decision brief for [#122](https://github.com/TronkIshere/Luna-Dust/issues/122). Sources checked 2026-11-28. Channel approval belongs to the Project Owner.

## Release assumptions

Canto I and future mainline Cantos are free under [OQ-21](../../../OPEN_QUESTIONS_AND_DECISIONS.md#oq-21-business-model-decision). The Windows and Linux builds use a normal game account and the hosted game service. The shipping service runs with chain features disabled. Installing, signing in and playing require no wallet, NFT or external token.

## Options

| Channel | Verified policy and effect |
|---|---|
| **itch.io — proposed first public PC channel** | The terms allow publishers to set a free price. The Creator FAQ permits uploading builds for different platforms and describes DRM-free distribution. The quality guidelines restrict certain money-making and buy-in schemes. This supports evaluating a free, wallet-free Canto I listing. Any later real-value market or token feature needs a separate policy check and written platform clarification where necessary. [Terms](https://itch.io/docs/legal/terms#8-transactions-and-fees) · [Creator FAQ](https://itch.io/docs/creators/faq) · [Quality guidelines](https://itch.io/docs/creators/quality-guidelines) |
| **Project website with public binary hosting — fallback** | A project download page can point to a separately managed public binary host. GitHub Releases supports binary downloads with each asset under 2 GiB. The current development repository is private, so use a separate public release-only repository or a public artifact host if this fallback is selected. Keep development history private. The team owns download integrity, update distribution and support. [GitHub Releases](https://docs.github.com/en/repositories/releasing-projects-on-github/about-releases) |
| **Steam — possible later channel for the wallet-free version** | Steamworks excludes blockchain applications that issue or allow exchange of cryptocurrencies or NFTs. At the time of review its onboarding page listed a $100 app fee, a 21-day wait after paying for the first few titles, and a public Coming Soon page for at least two weeks. Consider Steam later for the genuinely chain-free distribution after confirming the submitted client and connected service comply. A client flag alone is insufficient if players can access prohibited functionality through the product. [Steamworks onboarding](https://partner.steamgames.com/doc/gettingstarted/onboarding) |
| **Epic Games Store — possible later storefront** | Epic requires standard publisher onboarding. Its distribution agreement allows blockchain elements only after disclosure, review, and a signed Blockchain Rider. Epic also requires ratings for blockchain products. This is a candidate after G3/G4 and separate approval, subject to the rider, regional restrictions and current submission requirements. [Publisher onboarding](https://store.epicgames.com/distribution/) · [Distribution Agreement](https://cdn2.unrealengine.com/egs-distribution-agreement-831c3b1b8ec4.pdf) · [Ratings guidance](https://dev.epicgames.com/docs/epic-games-store/requirements-guidelines/content-ratings/ratings-overview) |

## Recommendation for owner decision

Select **itch.io for first public release** and **a project download page with a public binary host as a fallback**. This keeps Windows and Linux in scope and gives the team a release channel that requires no Steam or Epic onboarding for the first launch. Defer Steam and Epic listings until there is a separate reason and enough capacity to support them.

After the owner selects a channel, [#123](https://github.com/TronkIshere/Luna-Dust/issues/123) prepares the listing, supported OS packages, download and update instructions, service health check, and chain-disabled smoke test. It also records the exact release digest and platform policy recheck before submission. The release decision stays with G2.

## Future blockchain distribution

Keep Phase 9's sequence of an off-chain in-game marketplace before the Solana item bridge. Preserve wallet-free story and gameplay across supported channels. Any later product that exposes real-value token or NFT functions needs G3/G4, a fresh decision about its channel and regions, and review of client, shared-account, backend and external-link behavior as a whole. Store acceptance for Canto I does not establish acceptance of those later features.
