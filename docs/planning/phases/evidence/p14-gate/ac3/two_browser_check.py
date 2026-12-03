# P14 GATE-01 AC3: two wallets in two independent browsers (Chromium, Firefox) on the real item page.
# Each browser gets a Wallet Standard test wallet; its key stays in this harness (like an extension), the page only
# sees connect / signMessage / signTransaction. Devnet only, throwaway keys.
import base64, json, os, secrets, subprocess, sys, time, urllib.request
import base58
from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PrivateKey
from cryptography.hazmat.primitives import serialization
from playwright.sync_api import sync_playwright

S = sys.argv[1]; OUT = S + "/ac3"; URL = "http://127.0.0.1:18090"; RPC = "https://api.devnet.solana.com"
W = "/mnt/c/Users/ADMIN/AppData/Local/Temp/claude/c54e809e1219beb4/8555162d-7058-4931-bfc4-69e08438b102/scratchpad"
DC = ["docker", "compose", "--env-file", S + "/devnet.env", "-f", "D:/MiniProject/Luna-Dust/server/compose.devnet.yml"]
log = {"started": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()), "steps": []}
def step(who, what, **kv):
    log["steps"].append({"who": who, "step": what, "t": time.strftime("%H:%M:%S"), **kv}); print(who, what, kv, flush=True)
    json.dump(log, open(OUT + "/ac3.json", "w"), indent=1)
def call(m, p, b=None, t=None):
    h = {"Content-Type": "application/json"}
    if t: h["Authorization"] = "Bearer " + t
    with urllib.request.urlopen(urllib.request.Request(URL + p, json.dumps(b).encode() if b is not None else None, h, method=m)) as r: return json.load(r)
def psql(q): return subprocess.run(DC + ["exec", "-T", "postgres", "psql", "-U", "luna", "-d", "luna", "-At", "-c", q], capture_output=True, text=True, check=True).stdout.strip()

class Wallet:
    def __init__(self, label):
        self.key = Ed25519PrivateKey.generate(); self.label = label
        self.pub = self.key.public_key().public_bytes(serialization.Encoding.Raw, serialization.PublicFormat.Raw)
        self.address = base58.b58encode(self.pub).decode()
    def sign(self, kind, data):
        b = bytes(data)
        if kind == "msg": return list(self.key.sign(b))
        n = b[0]; msg = b[1 + 64 * n:]; required = msg[0]; keys = [msg[4 + 32 * i: 36 + 32 * i] for i in range(required)]
        i = keys.index(self.pub)  # the wallet signs only its own slot
        return list(b[:1 + 64 * i] + self.key.sign(msg) + b[1 + 64 * (i + 1):])
    def script(self):
        return """(() => {
  const account = { address: '%s', publicKey: Uint8Array.from(%s), chains: ['solana:devnet'], features: ['solana:signTransaction', 'solana:signMessage'] };
  const wallet = { version: '1.0.0', name: 'Luna Test Wallet %s', icon: 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciLz4=',
    chains: ['solana:devnet'], accounts: [account], features: {
      'standard:connect': { version: '1.0.0', connect: async () => ({ accounts: [account] }) },
      'standard:events': { version: '1.0.0', on: () => () => {} },
      'solana:signTransaction': { version: '1.0.0', supportedTransactionVersions: ['legacy'],
        signTransaction: async (...inputs) => Promise.all(inputs.map(async (i) => ({ signedTransaction: Uint8Array.from(await window.lunaWalletSign('tx', Array.from(i.transaction))) }))) },
      'solana:signMessage': { version: '1.0.0',
        signMessage: async (...inputs) => Promise.all(inputs.map(async (i) => ({ signedMessage: i.message, signature: Uint8Array.from(await window.lunaWalletSign('msg', Array.from(i.message))) }))) } } };
  const callback = ({ register }) => register(wallet);
  window.addEventListener('wallet-standard:app-ready', (e) => callback(e.detail));
  document.addEventListener('DOMContentLoaded', () => window.dispatchEvent(new CustomEvent('wallet-standard:register-wallet', { detail: callback })));
})();""" % (self.address, json.dumps(list(self.pub)), self.label)

def fund(address):
    env = {**os.environ, "MSYS_NO_PATHCONV": "1"}
    return subprocess.run(["wsl", "-d", "Ubuntu-24.04", "--", "/usr/local/bin/node", W + "/holder/holder.mjs", "fund", RPC,
                           "/mnt/c/Users/ADMIN/.luna-dust/devnet-authority.json", address, "10000000"], capture_output=True, text=True, check=True, env=env).stdout.strip().splitlines()[-1]

def player(tag, wallet):
    cred = {"email": f"ac3-{tag}-{secrets.token_hex(3)}@example.invalid", "password": secrets.token_urlsafe(14)}
    reg = call("POST", "/auth/register", cred); step(tag, "account registered (API)", account=reg["accountId"], wallet=wallet.address, funded=fund(wallet.address))
    return cred, reg["accountId"]

def open_page(browser, wallet, cred, tag):
    ctx = browser.new_context(); ctx.add_init_script(wallet.script())
    ctx.expose_function("lunaWalletSign", wallet.sign)
    page = ctx.new_page(); page.goto(URL + "/custody/v1/items.html")
    page.fill("input[name=email]", cred["email"]); page.fill("input[name=password]", cred["password"]); page.click("#login button[type=submit]")
    page.wait_for_selector("#account:not([hidden])")
    page.click("#start-link"); page.wait_for_selector("#link-page:not([hidden])")
    link = ctx.new_page(); link.goto(URL + page.get_attribute("#link-page", "href"))
    link.click(f"text=Sign with Luna Test Wallet {wallet.label}"); link.wait_for_selector("#status:has-text('Linked')")
    link.screenshot(path=f"{OUT}/{tag}-1-linked.png"); link.close()
    page.click("#load-wallet"); page.wait_for_function("a => document.getElementById('wallet-address').textContent === a", arg=wallet.address)
    step(tag, "wallet linked on the link page (signMessage) and shown on the item page", browser=browser.browser_type.name, version=browser.version)
    page.screenshot(path=f"{OUT}/{tag}-2-page.png", full_page=True)
    return page

def wait_for(page, selector, limit=180):
    t0 = time.time()
    while time.time() - t0 < limit:
        if page.locator(selector).count(): return round(time.time() - t0, 1)
        page.click("#refresh"); page.wait_for_timeout(3000)
    raise TimeoutError(selector)

A, B = Wallet("A"), Wallet("B")
credA, accA = player("A", A); credB, accB = player("B", B)
tokA = call("POST", "/auth/login", credA)["accessToken"]
item = next(g["id"] for g in call("GET", "/sanctuary/trades/v1/inventory", t=tokA)["gear"] if g["template_id"] == "knight_sword")
# In game, before the item page: A unequips the sword at the Forge (the page offers export only for unequipped gear).
req = urllib.request.Request(URL + "/sanctuary/forge/maintenance", json.dumps({"operation": "unequip", "item": item}).encode(),
                             {"Content-Type": "application/json", "Authorization": "Bearer " + tokA, "Idempotency-Key": secrets.token_hex(8)}, method="POST")
step("A", "sword unequipped in game (Forge API)", http=urllib.request.urlopen(req).status)
with sync_playwright() as p:
    chromium, firefox = p.chromium.launch(), p.firefox.launch()
    pa = open_page(chromium, A, credA, "A"); pb = open_page(firefox, B, credB, "B")
    # A: export from the in-game list (server pays), then follow it to the wallet
    pa.locator(f"#in-game li:has(code:text-is('{item}')) button").click()
    s = wait_for(pa, f"#on-chain li:has(code:text-is('{item}')) input[aria-label='Ví nhận quà']")
    step("A", "export applied, item listed on chain with the A actions", item=item, seconds=s, asset=psql(f"SELECT asset FROM chain_assets WHERE item_id='{item}'"))
    pa.screenshot(path=f"{OUT}/A-3-exported.png", full_page=True)
    # A: gift to B's wallet, confirming the dialog that names the recipient and the fee
    row = pa.locator(f"#on-chain li:has(code:text-is('{item}'))")
    row.locator("input[aria-label='Ví nhận quà']").fill(B.address)
    dialog = {}
    pa.once("dialog", lambda d: (dialog.update(text=d.message), d.accept()))
    row.locator("button:has-text('Tặng qua ví')").click()
    pa.wait_for_selector(f"#on-chain li:has(code:text-is('{item}')) a:has-text('Xem giao dịch')")
    gift = pa.locator(f"#on-chain li:has(code:text-is('{item}')) a:has-text('Xem giao dịch')").get_attribute("href")
    step("A", "gift signed by wallet A and sent from the page", confirm_dialog=dialog.get("text"), explorer=gift)
    pa.screenshot(path=f"{OUT}/A-4-gifted.png", full_page=True)
    # B (Firefox): sees the sword once the holder refresh runs, returns it with one signature
    s = wait_for(pb, f"#on-chain li:has(code:text-is('{item}')) button:has-text('Đưa về game')")
    step("B", "B sees the gifted sword as its own on chain", seconds=s)
    pb.screenshot(path=f"{OUT}/B-3-received.png", full_page=True)
    pb.locator(f"#on-chain li:has(code:text-is('{item}')) button:has-text('Đưa về game')").click()
    s = wait_for(pb, f"#in-game li:has(code:text-is('{item}'))")
    ret = psql(f"SELECT signature FROM asset_operations WHERE item_id='{item}' AND kind='return' AND status='applied' ORDER BY created_at DESC LIMIT 1")
    step("B", "return signed by wallet B; the sword is in B's in-game list", seconds=s, return_signature=ret)
    pb.screenshot(path=f"{OUT}/B-4-returned.png", full_page=True)
    pa.click("#refresh"); pa.wait_for_timeout(2000)
    step("A", "A no longer has the sword", in_game=pa.locator(f"#in-game li:has(code:text-is('{item}'))").count(),
         a_holds=pa.locator(f"#on-chain li:has(code:text-is('{item}')) button:has-text('Đưa về game')").count())
    pa.screenshot(path=f"{OUT}/A-5-after.png", full_page=True)
    chromium.close(); firefox.close()
log["history"] = psql(f"SELECT kind||' '||status||' '||wallet||' '||coalesce(signature,'') FROM asset_operations WHERE item_id='{item}' ORDER BY created_at").splitlines()
log["finished"] = time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()); json.dump(log, open(OUT + "/ac3.json", "w"), indent=1); print("done")
