"""El navegador y la APK de prueba comparten una API real y desechable."""

from playwright.sync_api import expect, sync_playwright


def kitchen():
    with sync_playwright() as pw:
        browser = pw.chromium.launch()
        try:
            page = browser.new_page()
            page.goto("http://127.0.0.1:8080", wait_until="networkidle")
            page.get_by_role("button", name="Cocina").first.click()
            receipt = page.locator(".receipt").filter(has_text="Luna")
            expect(receipt).to_contain_text("Pendiente", timeout=150000)
            expect(receipt).to_contain_text("S/ 35.00")
            receipt.get_by_role("button", name="Empezar preparación").click()
            expect(receipt).to_contain_text("En preparación", timeout=15000)
            page.get_by_role("button", name="Ventas", exact=True).click()
            expect(page.locator(".metrics")).to_contain_text("S/ 35.00", timeout=100000)
            expect(page.locator(".state")).to_have_text("Entregado")
            page.screenshot(path="android/build/reports/ventas.png", full_page=True)
            print(
                "Compra Android, preparación web, entrega Android y ventas web verificadas."
            )
        finally:
            browser.close()


if __name__ == "__main__":
    kitchen()
