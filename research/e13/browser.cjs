const { chromium } = require("playwright-core");

async function run() {
  const [executablePath, origin] = process.argv.slice(2);
  const browser = await chromium.launch({ executablePath });
  try {
    const page = await browser.newPage();
    await page.route("**/*", route => route.request().url().startsWith(origin + "/")
      ? route.continue() : route.abort());
    await page.goto(origin);
    const result = page.locator("#result[data-status]");
    await result.waitFor({ timeout: 15000 });
    const output = await result.innerText();
    if (await result.getAttribute("data-status") !== "pass") throw new Error(output);
    console.log(output);
  } finally {
    await browser.close();
  }
}

run().catch(error => {
  console.error(error);
  process.exitCode = 1;
});
