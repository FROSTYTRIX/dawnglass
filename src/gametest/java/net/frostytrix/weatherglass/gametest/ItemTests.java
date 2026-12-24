package net.frostytrix.weatherglass.gametest;

final class ItemTests {
    private ItemTests() {
    }

    static void addTo(TestIndex index) {
        index.test("smoke", helper -> helper.succeed(), 20);
    }
}
