# P12.4.3 Living Sanctuary

Scope of [#514](https://github.com/TronkIshere/Luna-Dust/issues/514) is the hosted web game and Java service. Apply V38 through the normal Flyway startup. The legacy two-hero protocol remains compatible for unplanned departures. New web parties use four heroes per account.

## Players

- Select a player on the street or in the list and invite them. To find strangers, create a party in Quest Board → Activity, pick a route and use Recruit for 30 min. Review the applications on that paper. The leader can reserve a seat for two minutes. The applicant confirms to join. A held place counts against the eight seats even if an invitation is outstanding.
- Area chat requires live Sanctuary presence. Party chat requires active membership, follows the party into the expedition and hides messages sent before joining. World can be switched off under Filters. The message menu offers mute for this visit, persistent block, and reporting. Reports are stored for moderation in sanctuary_chat_reports. Game notices are separate. The server allows five messages including one danger ping per ten seconds per sender. Opening the feed retrieves the last 40 visible messages. A nightly job deletes messages older than 7 days. Reported messages are kept for moderation.
- All members see the route, difficulty and gameplay conditions before they confirm. The server rechecks the plan under the party lock at embark. A stale request fails before supplies are taken. Refreshing the lobby replaces the revision, drops obsolete confirmations and shows old and new terms. Public paper titles and artwork do not affect readiness. Recruitment postings are requests for members. The live party plan is the source of truth for departure.
- The default route for the new preparation panel is Root-Mother on Easy. Actual character level restrictions still apply. The service reads gameplay values from the paper terms and active light modifier. Dynamic event publishing and director rules belong to later phases.

## Regression checks for #521

- Service tests with PostgreSQL include CoopApiTest, QuestEnrollmentApiTest, QuestBoardApiTest and SanctuaryTest. Test sanctuaryRechecksTermsBeforeAnyPacking changes a reward from 20 to 35 after both players are ready with one bottle of oil packed. It checks the unchanged oil stock, zero active runs, rejection of the old revision and success after both players confirm again. The cosmetic title change preserves both votes.
- sanctuaryChatScopesModerationAndFloodControl runs two independent parties and checks cross-party isolation, departure, joining again, block, report, unblock and rate limits. The last-seat test races two approvals plus an outstanding direct invite. Only one reservation succeeds.
- Build web-game and run node tools/e2e-online.mjs --only living-board,living-sanctuary,well-dust-race against a local service with the seed 1 mining fixture. The first two scenarios independently exercise a published paper and a street profile. The street check blocks a chat sender while difficulty changes, verifies both clients see the reset, unblocks the sender, reconfirms and pings from the dungeon. The mining regression checks the two-account shared cap on the last hit.
- These are functional checks. The 100-player load test and live moderation operations are outside these results.
