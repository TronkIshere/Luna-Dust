-- #519. An outbreak paper stays up for hours, so a failed hunt may be tried again on the same paper.
-- Unfinished and paid contracts stay unique. QuestContracts decides which papers allow the retry.
ALTER TABLE quest_contracts DROP CONSTRAINT quest_contracts_paper_id_account_id_key;
CREATE UNIQUE INDEX quest_contract_once ON quest_contracts(paper_id,account_id) WHERE paid IS DISTINCT FROM 0;
