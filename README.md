# Kitchtally

**An offline pantry tracker for Android and iPhone. Know what's at home, what's almost out, and how many meals you can still cook.**

🌐 **[rachitratnammudaliar.github.io/Kitchtally](https://rachitratnammudaliar.github.io/Kitchtally/)**

Rice, atta, bread, onions, shampoo: add the things you keep at home, tap **＋** when you buy more, **−** when you use some, and **Shared** when you cook for friends. Kitchtally counts what's left, warns you before it runs out, builds your shopping list and shows a weekly summary. Your data never leaves your phone: no internet, no account, no ads and no tracking.

<p>
  <img src="docs/screenshots/home.png" width="200" alt="Pantry with stock counts and quick buttons">
  <img src="docs/screenshots/item.png" width="200" alt="Item details with history and prices">
  <img src="docs/screenshots/shopping.png" width="200" alt="Shopping list">
  <img src="docs/screenshots/week.png" width="200" alt="Weekly summary">
</p>
<p>
  <img src="docs/screenshots/cook.png" width="200" alt="Cook a meal">
  <img src="docs/screenshots/adjust.png" width="200" alt="How much is left, in %">
  <img src="docs/screenshots/edit.png" width="200" alt="Counting meals">
  <img src="docs/screenshots/purchase.png" width="200" alt="Purchase with price check">
</p>

## Install

Download from **[Releases](../../releases/latest)**. Kitchtally isn't in an app store yet, so your phone asks you to confirm the first time.

| Device | File | Requires |
|---|---|---|
| Android | `Kitchtally-x.y.z-Android.apk` | Android 8.0+ |
| iPhone, iPad | `Kitchtally-x.y.z-iOS.ipa` | iOS 16+, installed with a sideloading tool |

<details>
<summary><b>Android</b></summary>

1. Download the APK on your phone and open it. If Android asks, allow your browser or Files app to **install unknown apps**.
2. If Play Protect warns about an unknown developer, tap **More details → Install anyway**.
3. **Samsung Galaxy (One UI 6+):** if the install is blocked, turn off **Settings → Security and privacy → Auto Blocker**, install, then turn it back on.

Updates install over the old version and keep your data.
</details>

<details>
<summary><b>iPhone and iPad</b></summary>

1. On a Windows PC or Mac, install **[Sideloadly](https://sideloadly.io)** or **[AltStore](https://altstore.io)**.
2. Connect your iPhone, drag in `Kitchtally-x.y.z-iOS.ipa`, and sign in with your Apple ID.
3. On the iPhone, open **Settings → General → VPN & Device Management**, tap your Apple ID and choose **Trust**. Also turn on **Settings → Privacy & Security → Developer Mode**.

With a free Apple ID the app must be refreshed every 7 days (AltStore does this automatically). Your data stays on the phone.
</details>

## Features

**Pantry** (swipe between Available, Out of stock and All items)
- Items with a photo (camera or gallery), category, and how they're counted: pieces, packets, bottles, boxes, bags, **% left**, grams, kg, ml or litres
- **% left** for bread, oil, ketchup and opened packets: "80% left", "Full". Each − takes off 25% (or your own amount, like 5% for oil), and tapping the amount lets you pick 100 / 75 / 50 / 25% / Empty
- **Meals:** switch on "Count meals" and say how many meals something makes (1 pack of spaghetti = 4 meals, 5 onions = 8). Items then show "4 pieces left · about 6 meals", and turn red when one meal is left. Off for salt, oil and spices
- **🍳 Cook a meal** (turn on Cooking and planning in Settings): tick what you're cooking with and tap Cooked. One meal comes off each item, or one tap for things like oil, in one go
- **"Almost out"** under any item at its low point (25% for % items, or the number of meals you choose). No notifications, just the line
- **＋** adds one more (a full one for % items, a whole pack for eggs, the bag size you usually buy for kilos and grams). **−** uses the item's amount per tap. **Shared** counts cooking with friends, quantity only
- **Any amount:** tap the amount to use, share or buy any number, or set what's left after counting
- Grams and millilitres are priced per kg and per litre
- Every quick action can be undone, and stock never goes below zero
- "Check it's fresh" after 3 days for short-life items (bread, milk) and 10 days for medium (vegetables, eggs). Long-life items like salt never nag

**Purchases**
- Quantity, date, total paid **or** price per kg / per packet (it works out the other), shop and an optional receipt photo
- **Price check:** "💡 Cheaper at Lidl last time: €1.59 each"
- "These make about … meals" for items that count meals
- Shops: IKI, Norfa, Maxima, Lidl, Rimi, Pepco, or type your own

**Shopping list** (its own tab)
- **Grouped by shop**, so you finish IKI before going to Lidl
- **Tick as you shop, then Done shopping** logs everything you bought in one tap
- **Share** the list as text to WhatsApp or anywhere
- Type anything at the top, like candles or foil. Typing a pantry item's name marks that item instead
- **Bought…** logs any purchase, on the list or not: search, your usual buys, or a new item by name, with amount, price, shop and **On sale**
- **🧾 Shop trip** logs a whole receipt at once and checks it against the receipt total
- **📷 Barcodes:** link a product once, then scanning opens it (offline). Shop weighing labels are skipped
- Ticking shows the ticked total and what's left of your weekly budget
- **🎁 Got for free** adds gifts and things friends leave you, many at once: they go into stock and Inventory (worth is optional) but never count as spending
- **More** moves an item to ASAP, Priority or Anytime, and **Hide until I buy it** hides an item until you next buy it
- Each item has one **On the shopping list** choice: Automatic, Add now, Not sure, or No need again (shown last under All items)
- Swipe between **To buy**, **Bought this week** and **Skipped**
- An estimate of the total at last prices

**Inventory** (its own tab)
- Everything you have at home and what it's worth, using the value of remaining purchases on Android (oldest first within the selected brand)
- Long-lasting things and everyday food shown apart, grouped by type, with a Running low filter

**Quick log and Say it**
- **⚡ Quick log** for food that isn't in your pantry, like a meal outside or a snack: Eating out, Snack, Treat or Other, with what it was and what it cost (both optional). It counts in your week but never becomes an item
- **🎤 Say it:** "ate 2 eggs", "bought rice for 3 euros", "kebab outside 6.50". The boxes fill in and you check them before anything is saved. It uses the phone's own voice typing, so it's free with no AI account, and you can type the sentence instead. Kitchtally itself never goes online

**Kits, order and brands**
- **Add many:** paste a whole list (a medicine kit) and it becomes one kit tile with one value for Inventory
- Hold any tile to move it to the front or end, or hide it from Pantry
- Brands inside an item, each with its own count and price; the app asks which one you used

**Weekly** (seven days from the day you choose, Monday by default)
- **On top:** Spent this week (groceries plus quick logs) and Consumed this week (what the things you used were worth), each compared with last week
- **🛒 Bought this week:** every purchase with amount, brand, day and price; free things at their worth. Tap one to fix or delete it
- **🍽️ Consumed this week:** every item you used, with what it was worth at the price you paid
- Your quick logs, with Edit and Delete
- **🗑️ Thrown away:** what you threw out and why (Expired, Went bad...), with what it cost you, kept apart from what you used
- An optional weekly and monthly budget
- **Start new week or month** from the ⋮ menu. From the exact moment you tap it, what you used earlier that day stops counting in the new week
- Go back to any earlier week

**Home screen widget** (Android): how many things are on your To buy list and what's almost out, with 🎤 and ⚡ buttons to log without opening the app. Tap it to open the list.

**Categories:** 🥬 Vegetables, 🍎 Fruit, 🌾 Staples, 🥫 Sauces & spreads, 🥛 Dairy & eggs, 🍗 Meat & protein, 🍞 Bread & bakery, 🌶️ Spices, 🍪 Snacks, 🥤 Drinks, 🧴 Personal care, 🧻 Household, 📦 Other, or your own. Type a name and Kitchtally picks the category, how it's counted, how long it lasts and whether to count meals: "Oil" becomes Staples, % left; "Potato" becomes Vegetables, pieces, counting meals.

**Themes:** Herb, Berry, Citrus, Midnight (true black) or Wallpaper (your phone's colours, Android 12+), in Light, Dark or Auto.

**Backup:** export to a file and import it on a new phone, Android or iPhone. Photos stay on the phone.

## Privacy

| | |
|---|---|
| Internet | None. The Android build fails if the app ever asks for internet access |
| Storage | Only on your phone, in the app's private storage |
| Cloud backup | Disabled on Android |
| Photos | Resized and kept in the app's private storage |

See [PRIVACY.md](PRIVACY.md).

## How it's built

| Platform | Built with |
|---|---|
| Android | Kotlin, Jetpack Compose, Material 3, Room |
| iPhone, iPad | Swift and SwiftUI, a port of the same logic with the same unit tests |

Unit tests cover stock counting, tap amounts, running-low and days-left estimates, prices per kg, weekly summaries and backups. They run for Android and on an iPhone simulator for every change, and an Android emulator checks that data from older versions upgrades correctly. Raising the number in `version.txt` builds both apps on GitHub Actions and publishes them together. The screenshots are taken by a robot that opens the app with sample data in an Android emulator.

```
app/   Android app
ios/   iPhone and iPad app (XcodeGen project)
```

```bash
./gradlew :app:assembleDebug                                    # Android (JDK 17, Android SDK)
cd ios && xcodegen generate && open Kitchtally.xcodeproj        # iOS (macOS, Xcode 15+)
```

## Licence

MIT © 2026 Rachit Ratnam Mudaliar

## About the developer

Built by **Rachit Ratnam Mudaliar**, a freelance software developer, bug tester and AI model evaluator in Kaunas, Lithuania. I build websites and Android apps, host them, and test software until it is reliable. Open to part-time and remote work.

[Portfolio](https://rachitmudaliar.dev) · [How hiring me works](https://rachitmudaliar.dev/hire/) · [LinkedIn](https://www.linkedin.com/in/rachitratnammudaliar)

### Android 2.0
Weekly → Daily breakdown & export shows the week, calendar month or a custom range of up to 366 days. Missing costs are excluded. Shop trip → Paste receipt accepts one product and line total per line. Check quantities and skipped rows manually. Deposits only affect receipt matching. Imports add records and can duplicate items. Export the pre-import copy from Settings if needed. Photos are excluded.
The first nonempty stock snapshot on each active day rotates through seven local weekday slots. It excludes photos and disappears on uninstall. Export a copy for safekeeping. Quantities in voice input are suggestions to review before logging.
