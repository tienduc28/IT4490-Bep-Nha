import { chromium } from "@playwright/test";
import assert from "node:assert/strict";
const browser = await chromium.launch({ channel: "chrome", headless: true });
const p = await browser.newPage({ viewport: { width: 1280, height: 820 } });
p.setDefaultTimeout(5000);
p.on("pageerror", (e) => console.log("ERROR", e.message));
p.on("response", (r) => {
  if (r.status() > 399) console.log(r.status(), r.url());
});
const button = (name) =>
  p.getByRole("button", { name, exact: true }).first().click();
async function see(name) {
  await p.waitForTimeout(400);
  await p.screenshot({ path: "../tmp/" + name + ".png" });
  assert(
    await p.evaluate(
      () => document.documentElement.scrollWidth <= window.innerWidth,
    ),
    "overflow " + name,
  );
}
try {
  await p.goto(process.env.WEB_URL || "http://127.0.0.1:5173/");
  await see("welcome");
  await button("Đăng ký ngay");
  await p
    .locator("[name=email]")
    .fill("ui-" + crypto.randomUUID() + "@example.org");
  await p.locator("[name=password]").fill(crypto.randomUUID());
  await button("Tạo tài khoản");
  await p.waitForSelector(".banner");
  await button("Thêm thực phẩm");
  await p.locator("[name=qty]").fill("2");
  await p
    .locator("[name=expiry]")
    .fill(
      new Intl.DateTimeFormat("sv-SE", { timeZone: "Asia/Ho_Chi_Minh" }).format(
        Date.now() + 2 * 86400000,
      ),
    );
  await button("Lưu");
  await p.waitForSelector("article");
  await see("fridge");
  await p.setViewportSize({ width: 360, height: 790 });
  await see("mobile");
  await button("Gợi ý món ăn");
  await button("Gợi ý món ăn");
  await p.waitForSelector("article");
  await see("recipes");
  await button("Xem công thức");
  await button("Thêm vào thực đơn");
  await button("Xác nhận và lưu");
  await p.waitForSelector(".item");
  await see("shopping");
  await button("Đánh dấu");
  await button("Đã mua");
  await p.getByText("Nhập kho (1)").click();
  await p
    .locator("[type=date]")
    .last()
    .fill(new Date(Date.now() + 864000000).toISOString().slice(0, 10));
  await button("Kết thúc mua và nhập kho");
  await p.getByText("Đã nhập", { exact: true }).waitFor();
  await button("Tủ lạnh");
  await button("Ghi sử dụng");
  await button("Xác nhận");
  await p.locator("[role=dialog]").waitFor({ state: "hidden" });
  await button("Thực đơn");
  await see("plan");
  console.log("OK web");
} catch (e) {
  console.log((await p.locator("body").innerText()).slice(-500));
  await see("failed");
  throw e;
} finally {
  await browser.close();
}
