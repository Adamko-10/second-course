# Hands-On Delight Addition: Second Course

Hands-On Delight lets you cook by hand. Second Course is what comes after: you serve by hand.

- **Baking mat** (with Ube's Delight): roll the dough on the mat yourself.
- **Feasts**: serve the portions of every Farmer's Delight feast from the table.
- **Pies and cakes**: cut the slices with your knife.

Needs Farmer's Delight, Hands-On Delight and Diegesis. NeoForge 1.21.1. MIT licence.

## For developers

- `src/main`: the mod. One package per station: `mat`, `feast`, `slice` (both sides) and `client.mat`, `client.feast`,
  `client.slice`. Only the mat packages may name classes of Ube's Delight, and they are only loaded when it is installed.
- `src/gametest`: automatic server tests (`gradlew runGameTestServer`, and with `-PwithoutUbes` without Ube's Delight), not in the released jar.
