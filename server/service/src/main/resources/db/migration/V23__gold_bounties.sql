ALTER TABLE bounty_budget ADD COLUMN remaining_gold integer NOT NULL DEFAULT 240 CHECK (remaining_gold BETWEEN 0 AND 240);
ALTER TABLE bounty_payouts ADD COLUMN currency text NOT NULL DEFAULT 'luna_dust';
ALTER TABLE bounty_payouts DROP CONSTRAINT bounty_payouts_amount_check;
ALTER TABLE bounty_payouts ADD CHECK ((currency='luna_dust' AND amount=4) OR (currency='gold' AND amount=40));
