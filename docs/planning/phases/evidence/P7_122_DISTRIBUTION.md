# OQ-05 — Canto I distribution

Decision record for [#122](https://github.com/TronkIshere/Luna-Dust/issues/122). Sources checked and channel choices recorded from the Project Owner on 2026-11-28.

## Release assumptions

Canto I and future mainline Cantos are free under [OQ-21](../../../OPEN_QUESTIONS_AND_DECISIONS.md#oq-21-business-model-decision). The Windows and Linux builds use a normal game account and the hosted game service. The shipping service runs with chain features disabled. Installing, signing in and playing require no wallet, NFT or external token.

## Options

| Channel | Verified policy and effect |
|---|---|
| **itch.io — proposed first public PC channel** | The terms allow publishers to set a free price. The Creator FAQ permits uploading builds for different platforms and describes DRM-free distribution. The quality guidelines restrict certain money-making and buy-in schemes. This supports evaluating a free, wallet-free Canto I listing. Any later real-value market or token feature needs a separate policy check and written platform clarification where necessary. [Terms](https://itch.io/docs/legal/terms#8-transactions-and-fees) · [Creator FAQ](https://itch.io/docs/creators/faq) · [Quality guidelines](https://itch.io/docs/creators/quality-guidelines) |
| **Project website with public binary hosting — fallback** | A project download page can point to a separately managed public binary host. GitHub Releases supports binary downloads with each asset under 2 GiB. The current development repository is private, so use a separate public release-only repository or a public artifact host if this fallback is selected. Keep development history private. The team owns download integrity, update distribution and support. [GitHub Releases](https://docs.github.com/en/repositories/releasing-projects-on-github/about-releases) |
| **Steam — possible later channel for the wallet-free version** | Steamworks excludes blockchain applications that issue or allow exchange of cryptocurrencies or NFTs. At the time of review its onboarding page listed a $100 app fee, a 21-day wait after paying for the first few titles, and a public Coming Soon page for at least two weeks. Consider Steam later for the genuinely chain-free distribution after confirming the submitted client and connected service comply. A client flag alone is insufficient if players can access prohibited functionality through the product. [Steamworks onboarding](https://partner.steamgames.com/doc/gettingstarted/onboarding) |
| **Epic Games Store — possible later storefront** | Epic requires standard publisher onboarding. Its distribution agreement allows blockchain elements only after disclosure, review, and a signed Blockchain Rider. Epic also requires ratings for blockchain products. This is a candidate after G3/G4 and separate approval, subject to the rider, regional restrictions and current submission requirements. [Publisher onboarding](https://store.epicgames.com/distribution/) · [Distribution Agreement](https://cdn2.unrealengine.com/egs-distribution-agreement-831c3b1b8ec4.pdf) · [Ratings guidance](https://dev.epicgames.com/docs/epic-games-store/requirements-guidelines/content-ratings/ratings-overview) |

## Owner decision

Publish the free Windows and Linux release on **itch.io**. Also plan a **GitHub Releases mirror** from a separate public release-only repository. Publish only reviewed player packages, release notes and SHA-256 checksums. Verify that the packages contain no secrets, server-only configuration, private assets or development history. Skip the mirror if secure separation or package review cannot be verified. Keep the development repository private.

Consider **Epic Games Store** when publisher paperwork, ratings, submission requirements and ongoing support are practical. Assess the Blockchain Rider separately before submitting any blockchain-enabled product. Steam remains an evaluated option outside the launch plan.

[#123](https://github.com/TronkIshere/Luna-Dust/issues/123) prepares the listing, supported OS packages, download and update instructions, service health check, and chain-disabled smoke test. It also records the exact release digest and platform policy recheck before submission. The release decision stays with G2.

## Future blockchain distribution

Keep Phase 9's sequence of an off-chain in-game marketplace before the Solana item bridge. Preserve wallet-free story and gameplay across supported channels. Any later product that exposes real-value token or NFT functions needs G3/G4, a fresh decision about its channel and regions, and review of client, shared-account, backend and external-link behavior as a whole. Store acceptance for Canto I does not establish acceptance of those later features.

## Solana ecosystem outreach

Solana publishes `games@solana.org` for game developers. A commercial project can ask the gaming team about technical guidance, ecosystem introductions, co-marketing criteria and suitable funding programs. The Foundation directs commercial applicants to consider convertible grants and assesses public benefit and development milestones. Funding applications go through its published form. A reply or application does not confer endorsement, funding or permission to use partnership branding. [Solana gaming contact](https://solana.com/vi/solutions/gaming-and-entertainment) · [Foundation grants and funding](https://solana.org/grants-funding)

### Draft outreach email

**To** `games@solana.org`

**Subject** Luna-Dust — ecosystem support for a commercial tactical RPG

Hello Solana Gaming team,

I'm building Luna-Dust, an independent commercial dark-fantasy tactical RPG. The main story chapters are free. Players will be able to play the first chapter with a normal game account, without a wallet. Our goal is to build a long-lived community around tactical expeditions, an ongoing story and shared world events.

We've completed a Solana devnet proof of concept for wallet linking and settlement reconciliation. Our plan is to start with in-game trading and evaluate an optional Solana item bridge once the gameplay and ownership model are ready. Real-value features would follow separate economic, legal and security reviews. We can share a playable build and a short technical overview when ready.

Could you point us to the right person or program for technical guidance, ecosystem introductions and potential co-marketing or funding? We'd also appreciate any requirements for using Solana ecosystem or partnership branding if a relationship is formally established.

Thank you,

[Name], Luna-Dust

[Public project or demo link]
