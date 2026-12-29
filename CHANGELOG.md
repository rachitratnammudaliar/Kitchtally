# Changelog

## 2.0.0 · Android
- Seven rotating local weekday snapshots, preferred shop, multipack entry, unusual price warnings and brand-aware expiry.

- Paste receipt text, confirm quantities and review line discounts. Refundable deposits affect receipt comparison only.
- Review remaining batches, personalised portions and recipe costs. Export daily figures from Weekly and preview backups before import.

- Weekly, waste and inventory use purchase batches. Earlier uses keep their cost after later purchases. Unpriced amounts are indicated separately. When no brand is selected, the oldest available purchase is used first.
- Preview cost and stock in Quick Log. Check unit prices before saving purchases. Separate brands and incomplete receipt lines on shopping trips.
- Keep gifts separate from spending after edits. Apply weekly resets consistently. Check available stock when logging waste or cooking a recipe.

## 1.32.0

Android first; iPhone follows.

- **Weekly, simpler:** three parts. On top, what you spent and what the things you consumed were worth, each compared with last week, plus whether your stock grew or you ate from it. Then **Bought this week**: every purchase with its amount, brand, day and price (free things at their worth, with 🎁). Then **Consumed this week**: everything you used, with what it was worth at the price you paid. Tap a purchase to fix or delete it; tap a used item to open it. Long weeks show the first 6 of each list, with Show all. + Add next to Bought logs a purchase straight from Weekly
- Long-lasting things are no longer a separate list on Weekly. They show in Bought and Consumed like everything else, so the numbers add up. "Your week in short" and "Used by type" are gone
- **Brand in the log box:** when you log a purchase or a use with + Log, pick the brand (Yippee, Maggi) right there, or type a new one

## 1.31.0

Android first; iPhone follows.

- **Fix with AI:** Pantry › ⋮ › Fix with AI. Copy your pantry, paste it into Claude or ChatGPT, say what's wrong, and paste back the change lines it writes (SET, USED, RENAME, CATEGORY, NOTE, KIT, KIT VALUE, ADD TO KIT, HIDE, SHOW, DELETE). You see every change first; anything it can't match is skipped, and deletes stay off until you tick them. The app stays offline
- Notes can now be much longer (4000 characters); before, long notes were cut at 500
- Inventory by type: your own categories now land in the right group. "Health And Fitness" (Creatine) counted as Food; it's now Medical. Vitamins and supplements count as Medical too

## 1.30.0

Android first; iPhone follows.

- **Kits (Medicine kit and others):** ⋮ › Add many. Paste your whole list, one thing per line ("Paracetamol, 20 tablets, 03/2027"); only the name is needed. It becomes one kit tile on Pantry; tap it to see everything inside. Give the whole kit one value and Inventory counts the kit at that value. It's stock you already had, so nothing counts as spent
- **Your own order:** hold any tile (or a kit) to move it to the front or the end, put it back in its usual place, or hide it from Pantry. Hidden things stay in All items and Inventory. Hold an item to put it in a kit or take it out
- **Inventory by type:** one total for everything at home, then a total each for Food, Medical, Household and Personal care. Tap a total (or its chip) to see only those things
- **Brands inside an item:** name the brand or type when you buy (Yippee, Maggi). The item page shows each brand's count and price, asks which one you used, and Inventory values each at its own price

## 1.29.0

Android first; iPhone follows.

- **To buy finds your saved items:** start typing and your own items show up with their pictures and what's left. Tap one to put it on the list. Only something new becomes a note
- **Gifts and shop trips search right on the screen:** type, tap the item, enter how many and what it cost or is worth. No extra steps
- **Inventory:** one clear total, the estimated value of everything at home. Gifts are counted in it, with no separate line
- **Inventory filters:** All, Everyday and Long-lasting, so you can see the whole inventory or each half
- **Simpler:** the 🎤 and ⚡ buttons are gone from the top bar and the widget. Log a meal outside from Weekly › Quick logs › + Log
- **Spending:** Spent this week is no longer on the home screen (it's on Weekly), and this week's spending starts again from zero with this update
- **Thrown away:** its own section on Weekly, with the reason (Expired, Went bad, Spilled or broke) and roughly what it cost you. It no longer counts as something you used. Log it from Weekly › Thrown away › + Log. Tap one to take it back

## 1.28.0

Android first; iPhone follows.

- **Got for free:** for gifts and things friends leave you. On To buy, tap "Got things for free? Add them here" to add many at once, or tick 🎁 Got for free when logging one. They go into your stock and Inventory but never count as spending, in Weekly or your budget
- **What free things are worth:** optional. Type a rough value, or leave it empty: if you've bought that item before, Inventory values it at what you usually pay. It never becomes the usual price
- Inventory shows how many things you got for free and roughly what they were worth. Item history and Weekly mark them 🎁 free
- Say it: "got 5 noodles for free" or "friends left me 2 kg rice"
- Edit a purchase to switch Got for free on or off later

## 1.27.0

Android first; iPhone follows.

- **Bought something else:** on To buy, tap Bought… to log any purchase, on the list or not. Search your items, pick one of your usual buys, or type a new name to add it as an item on the spot. Enter how many, the price and the shop; stock, Inventory and Weekly update
- **Shop trip:** log a whole receipt in one go. Pick the shop, add each thing with its price (the same item twice adds up), type the receipt total and see straight away if anything's missing. One Save, one Undo
- **Barcode scanning:** scan a product's barcode. The first time, pick which item it is; after that, scanning opens it. Several barcodes can point to one item (a 3-pack and a 5-pack). Shop weighing labels are recognised and skipped. Works offline; the camera is only asked for when you first scan
- **On sale:** mark a purchase as a deal. Its price isn't used as the usual price or in "cheaper at" tips
- **Budget while shopping:** tick things on To buy and see their total and what's left of your weekly budget
- **Widget:** 🎤 and ⚡ buttons to log without opening the app
- Item pages show linked barcodes, with Unlink. Backups include barcodes and sale prices

## 1.26.0

Android first; iPhone follows.

- **Inventory:** a new tab with everything you have at home and what it's worth, using the value of remaining purchases on Android (oldest first within the selected brand). Long-lasting things and everyday food are shown apart, grouped by type, with Running low as a filter
- **Quick log:** tap ⚡ to log food that isn't in your pantry, like a meal outside or a snack. Pick Eating out, Snack, Treat or Other, add what it was and what it cost (both optional). It's never added as an item, and it counts in your week
- **Say it:** tap 🎤 and say "ate 2 eggs", "bought rice for 3 euros" or "kebab outside 6.50". The boxes fill in and you check them before anything is saved. It uses your phone's own voice typing, so it's free and needs no AI account. You can also type the sentence instead. Kitchtally itself still never goes online
- **Two numbers on top:** Spent this week (groceries plus quick logs) and Items used now sit at the top of Pantry and Weekly. Used today is gone. Weekly lists your quick logs; tap one to fix or delete it
- Budgets count quick logs too. Backups include them

## 1.25.1

Android first; iPhone follows.

- **Week agenda is back:** with Cooking and planning on, Pantry shows a Week agenda button next to Cook a meal. It had no way in since 1.24
- Clearer wording for the Cooking and planning switch in Settings

## 1.25.0

Android first; iPhone follows.

- **Themes:** pick Herb (green), Berry, Citrus, Midnight (true black) or Wallpaper (matches your phone's colours, Android 12 and later) in Settings under Look. Light, Dark or Auto too
- **Fewer switches:** each item has one "On the shopping list" choice (Automatic, Add now, Not sure, No need again) instead of three switches. Long-lasting and Winter stock sit under More options
- **One Cooking and planning switch** in Settings replaces three. Off by default; your recipes and plans are kept
- **Weekly:** tap "Spent buying" to see every purchase this week. "Your week in short" shows what was used most, cravings and what you threw away
- **Easier edits:** the amount you fix is shown in the item's own unit (grams, pieces, % left)

## 1.24.0

Android first; iPhone follows.

- **Swipe pages instead of scrolling:** Pantry has Available, Out of stock and All items. To buy has To buy, Bought this week and Skipped. Tap a label or swipe, like a photo carousel
- **All items:** every kind of item together, grouped by type, with the things you don't need to buy again at the very end. They no longer show under Out of stock
- **Weekly puts money first:** what you spent buying this week and what the things you used are worth, then Used today with Edit. Fix a wrong amount or delete a use on the spot. Tap a purchase under Bought this week to fix its amount or price
- **Start new week or month from the ⋮ menu** on Weekly, with a check and Undo. From the exact moment you start, what you used earlier that day stops counting in Used this week and in the cost. Nothing is deleted and your stock stays right
- **Cleaner Pantry:** the "pantry is stocked", "needs buying" and "bought new" boxes are gone, and so is the Show spending switch (money is always shown on Weekly)

## 1.23.0

Android first; iPhone follows.

- **A long-used item is spread over the days you used it:** a bag of rice you finish after 12 days adds one twelfth of its cost to each of those days, not the whole cost to the day it ran out. The weekly spend now shows the right amount in each week. Everyday items you use within a week count as before

## 1.22.0

Android first; iPhone follows.

- **Weekly spending follows what you use:** using 2 packets of noodles adds 2 packets' worth to the week, using half a bottle of ketchup adds half the bottle, at the average price you paid. Buying no longer counts by itself. Long-lasting things still count when bought, in Budget
- **A fresh week from Monday 7 December:** this week starts at zero. Older weeks keep their history
- **Cleaner home screen:** the Week agenda, Week plan and "Long-lasting, coming up" parts are gone. Use first (best-before) stays

## 1.21.0

Android first; iPhone follows.

- **Winter stock is now a switch:** open any item and turn on "Winter stock". It asks how many you need to buy, puts the item on the shopping list as "Stock up: 5", and counts the days it lasts. No special category to find or create. The Stock category still works too. Turning it off takes the item off the list again. The Plan screen is now just "Week plan": planned buys, estimates and shops

## 1.20.0

Android first; iPhone follows.

- **Start new month:** on the Week tab, next to Start new week. One tap starts a new month and a new week from today, so "This week" and "This month" start again from zero. Nothing is deleted: older weeks stay in the history, and Undo brings the old counting back

## 1.19.0

Android first; iPhone follows.

- **Plan screen:** a new "Plan: week and winter stock" button on Home. List what you plan to buy with how many and what you expect to pay (5 packets of pasta, about 10.00), marked This week or Winter stock. It adds up the estimates and compares the week with your budget. Below it you see how each stock item is lasting
- **Where to buy:** give each planned item a shop. Add a shop once with its name and a picture from your photos (the Maxima logo, say); the picture then shows beside the item. Pictures stay on your phone
- **Stock counts as you finish it:** buying 5 packets of pasta no longer lands in this week's spending. Each packet you finish adds its share of the bill to the week you finished it

## 1.18.0

Android first; iPhone follows.

- **Winter stock:** a new Stock category for rice, pasta and other grains you buy in bulk. Log the purchase (for example 5 packets for €10) and the item shows which day of the stock you are on, how many are left, and about how many days one lasts. Tap "Finished one" each time you finish a packet: the app learns how long they last, what a day costs and when it runs out. Stock stays off the weekly bill, like other long-lasting items
- **Switches for planning:** Settings → Features now has "Weekly planning" (Week agenda and Meal rhythm) and "Budgets". Switch them off to hide them; your plans and budget amounts are kept

## 1.17.0

Android first; iPhone follows.

- **Meal rhythm:** plan 14 meals a week (Monday brunch, Monday dinner, and so on) in the Week agenda and choose a dish for each. Slide how much of the cooked dish is left. The next meal opens only when it reaches 0%. When every planned meal is finished, start a new week with the same dishes

## 1.16.1
- **Cook once, eat several times (iPhone):** same as Android 1.16.0. On a dish, set how many meals one cooking gives. The Week agenda shows "6 meals from 2 cookings". Turn it off in Settings → Meals per cooking.
- **Fresh start for meals:** the dishes and planned meals you added before are cleared once with this update. Items, purchases, recipes and backups are untouched.

## 1.16.0
- **Cook once, eat several times:** on a dish, set how many meals one cooking gives (for example 3). The Week agenda shows "6 meals from 2 cookings" and each planned dish shows its meals. Turn it off in Settings → Meals per cooking.
- **Fresh start for meals:** the dishes and planned meals you added before are cleared once with this update, so you can build the catalogue again properly. Your items, purchases, recipes and backups are untouched. Android first, iPhone follows.

## 1.15.1
- **A real dish catalogue (iPhone):** same as Android 1.15.0. Each dish has a photo, a name and its ingredients, each marked Needed or Optional. A new full-screen dish page groups ingredients as To buy, You have and Optional. Needed ingredients you're out of or low on go onto the shopping list by themselves, and "Same as last week" plans last week's dishes again. Backups now include dishes, planned meals and the week agenda.

## 1.15.0
- **A real dish catalogue:** each dish has a photo, a name and its ingredients, and each ingredient is Needed or Optional. Only needed ingredients you're out of or low on count as missing. Optional ones never go on the shopping list.
- **New full-screen dish page:** ingredients are grouped as "To buy", "You have" and "Optional". Search your items, or type a new ingredient and add it on the spot. The save button shows how many you need to buy.
- **Automatic shopping list:** when a planned meal needs something you're out of or running low on, it goes onto the shopping list by itself.
- **Same as last week:** in Add a meal, one tap plans last week's dishes again.
- **Backups now include** dishes, planned meals and the week agenda. Dish photos stay on the phone, like item photos. Android first, iPhone follows.

## 1.14.1
- **Meals (iPhone):** same as Android 1.14.0. In the Week agenda, tap ＋ Meal, name a dish and tick what it needs from your items, in stock or not (a missing one can be added on the spot). The agenda shows what each meal is missing and builds the shopping list and cost estimate from all your meals. Dishes are saved for next week.

## 1.14.0
- **Meals:** in the Week agenda, tap ＋ Meal, name a dish (egg curry, aloo sabji) and tick what it needs from your items, in stock or not. Missing items can be added on the spot. The agenda shows what each meal is missing and builds the shopping list from all your meals, with the estimated cost against your weekly and monthly budgets.
- Dishes are saved, so next week you pick "Egg curry" and its ingredients come back. Edit or delete a dish any time. The day-by-day item planner is still there. Android first, iPhone follows.

## 1.13.1
- **Weekly and monthly budgets (iPhone):** same as Android 1.13.0. Set them in Settings → Spending (15 a week is about 65 a month). Plan your week in the Week agenda and it estimates what the missing items will cost and whether the plan fits the week and the month. Nothing about the budget shows on the home page. Long-lasting things are never counted.

## 1.13.0
- **Weekly and monthly budgets (Android):** set them in Settings → Spending (15 a week is about 65 a month). They don't show on the home page. Plan your week in the Week agenda and it estimates what the missing items will cost at your last prices, and tells you whether the plan fits the week and the month. The Weekly tab shows spending against the budget under Show spending. Long-lasting things (toothpaste, vitamins) are never counted. iPhone follows next.

## 1.12.0
- **Week agenda:** a new button on the home page. Plan the next 7 days by picking what you'll use each day. The agenda shows what you won't have enough of for the week and adds it to your shopping list in one tap ("Add all to shopping list"). It stays on your phone and isn't part of backups. Android and iPhone together.

## 1.11.0
- **The home page now shows what you have:** an "Available" list (low stock and soon-to-expire first, then A–Z) with filter chips: All, Running low, Expiring soon, Long-lasting and your categories. Things you've run out of sit in a collapsed "Out of stock" section. Long-lasting things stay out of "All" until you pick their chip or search.
- **Best-before dates:** add one when you buy (+3 days, +1 week, +1 month or pick a date). Items show "Best before in 3 days" and a "Use first" strip appears for anything expiring within 3 days. Expired? Tap Threw away to take it out of stock.
- **Reminders:** Settings → Reminders sends a notification at 9:00, 2 days before (or 0–7 days, your choice). It stays on your phone; the app still has no internet access.
- Database moves to version 10; your data and backups carry over. Android and iPhone together.

## 1.10.2
- The full list is back under the category tiles on the home page: scroll down to see every item, grouped by category, like before. Tap a tile to jump to just that category.

## 1.10.1
- iPhone gets everything from 1.10.0: the category-tiles home page with the "Needs buying" strip, long-lasting items (learned duration, run-out date, cost a month, best-before, "Long-lasting?" suggestion), best shop per item, the new shops (Depo, Silas) with hide in Settings, the Frozen and Health categories with Tidy categories, and optional cooking features (Settings → Features).

## 1.10.0
- **New home page:** tap a category tile (🥬 Vegetables, 🥛 Dairy & eggs, 🪥 Long-lasting…). A "Needs buying" strip shows what's on To buy, with the names.
- **Long-lasting items:** mark any item as long-lasting (toothpaste, vitamins, detergent). It stays off the weekly bill and is tracked on its own. Say about how many days one purchase lasts; after two purchases the app learns your real figure, and buying two at once counts for twice as long. It shows when it runs low (with an Add to shop button), what it costs a month, and an optional best-before date. Items you buy about once a month or less get a "Long-lasting?" suggestion.
- **Best shop** per item, from what you paid at each shop. New shops: Depo and Silas. Hide shops you don't use in Settings.
- **Cooking features are optional:** Recipes, the meal planner and Cook a meal are off by default (Settings → Features). Your recipes are kept.
- New categories: Frozen and Health. "Tidy categories" in Settings files items sitting in Other.
- Database moves to version 9; your data and backups carry over. Android first, iPhone follows.

## 1.9.1
- iPhone gets everything from 1.9.0: Not this week and breaks, Skipping section, skip all that's left, the new-week review, Treats & fun, the What's new note and the backup reminder. (Also includes Recipes and the meal planner, as in 1.8.0.)

## 1.9.0
- **Not this week:** on To buy, "More" lets you skip an item until the next week starts, or take a break for 2 weeks, 4 weeks, or until you add it back. Skipped items wait in their own "Skipping" section with an Add back button, and don't count in the badge, the estimate or Done shopping. Pantry shows a quiet "skipping" tag instead of a low-stock warning. "Skip all that's left" does the whole list in one tap.
- **New week review:** when a new week starts, To buy asks "Still want these?" so you can switch off what you don't feel like buying.
- **Treats & fun:** a new category (chocolate, soda, sweets). Items in it only come up on To buy from Thursday, ready for the weekend, unless you mark them as needing a refill.
- A **What's new** note appears once after each update, and a **backup reminder** appears after a month without one.
- Android first: iPhone follows in 1.9.1.
- Database moves to version 8; your data and backups carry over.

## 1.8.0
- New **Recipes** tab between Pantry and To buy. Add a dish, pick its ingredients from your pantry, mark each Needed or Optional, and set the usual amount. One cook makes 4 meals for you, or 2 if you share (you can change both numbers).
- Recipes are coloured by what you have: green can cook now, amber is only missing something optional, red is missing a needed item. "What can I cook?" filters to what's possible. Each recipe shows about how much a meal costs, from your last prices.
- Tap a recipe to cook it: change the amounts (25 / 50 / 75 / All, or type) and the stock goes down by that much. Undo is available. Missing items can be added to To buy from there.
- **Meal planner:** plan a recipe for a day or "this week". What's missing for planned meals shows at the top of To buy, with the reason ("for Chole · Tue"). Meals you don't plan add nothing.
- To buy now has **ASAP, Priority and Anytime** sections. Use "More" on an item to move it. They reset to Priority once you buy the item.
- Database moves to version 7; your data and backups carry over.

## 1.7.0
- New "Bought on a craving" switch on a purchase. Weekly shows how much went on cravings (could have skipped).
- New "No need to buy again" switch on an item. It never appears on the shopping list and sits in its own group at the bottom of Pantry.
- Database moves to version 6; your data and backups carry over (older backups still restore).

## 1.6.1
(1.6.0 was published by mistake without the new code; 1.6.1 is the real one.)

## 1.6.0

**New**
- **Use part of one:** for packets, bottles and tubes, the Use box has **25% · 50% · 75% · All** and an **Other %** field. No more typing 0.5
- **Amounts read like people say them:** "½ packet left", "1½ packets", "Used a little", never 0.75 or 0.1
- **Start new week:** a button on Weekly. Today becomes day one of the new week, so a shop you do on the last day counts in the new week. After **Done shopping** late in the week, the app offers it. Undo is one tap
- **Report a problem** in Settings: opens your share menu with the app version, your phone model and the last error. Nothing is sent by itself

**Changed**
- Long-lasting things (face cream, perfume, dishwashing liquid) show only what you paid, in their own small section on Weekly
- The Spent card only says "more than the week before" when there was a week before
- The bars in the Spent card are plain bars again
- The "Counts in" setting on purchases is gone; Start new week replaces it

## 1.5.1

**Fixed**
- Crash when opening the Budget tab. The tab is gone: it was bigger than needed

**Changed**
- **Long-lasting things** (Personal care and Household: face cream, perfume, dishwashing liquid, toilet paper) no longer show in the weekly Bought, Used and Spent lists. They have their own small section at the bottom of Weekly, with what you bought and used, and what they cost this month
- The big "Shopping for next week" switch on Pantry and To buy is gone. To count a shop in next week, use **Count today's shop in next week** on Weekly, or set **Counts in** on a purchase
- Perfume, cologne and body spray are filed under Personal care

## 1.4.2

**New**
- **Count today's shop in next week:** one button on Weekly moves everything you bought today to next week, with Undo

## 1.4.1

**Fixed**
- "Remind me at 0" now means only when it's gone. Before, an item you use fast (like bread) could still show on the shopping list with 1 left because it guessed you'd run out in 2 days
- Setting the stock yourself (Count / Set) now removes the item from the shopping list if it was marked as needing a refill

## 1.4.0

**New**
- **Shopping for next week:** switch it on (top of Pantry and To buy) before you log a shop, and everything you buy counts in next week's summary and spending. It stays in your pantry stock right away, and the switch turns itself off when the new week starts
- **Counts in: This week | Next week** on every purchase, so you can move one you already logged: open it and change it
- **Week starts on:** choose any day, in Settings

**Changed**
- Backups carry the new "counts in" setting; older backups still open

## 1.3.0

**New**
- **% left:** count bread, oil, ketchup and opened packets as "80% left" instead of "1 packet". Tap the amount to pick 100 / 75 / 50 / 25% / Empty or type any %
- **Grams and millilitres**, still priced per kg and per litre
- **Meals:** "Count meals" shows "4 pieces left · about 6 meals" and turns red when one meal is left. Set it on the item or when you buy ("these make about 8 meals"). Running low can be set in meals (e.g. 2 meals) or in % (e.g. 10% for oil)
- **🍳 Cook a meal:** tick what you cooked with; one meal comes off each in one tap
- **"Almost out" line** under items at their low point, no notifications
- **Shopping list by shop**, with ticks and **Done shopping** to log everything at once, and **Share** to send the list as text
- **Price check:** shows when another shop was cheaper last time
- **Home screen widget** (Android): To buy count and what's almost out
- **Optional monthly budget** under Weekly → Show spending

**Changed**
- Money is out of sight: the Pantry no longer shows what you spent, and Weekly opens with what's new this week. Spending is one tap away
- How long things last: Short is 2 to 3 days, Medium 1 week to 10 days, Long 2 weeks or more (no freshness reminder)
- New items fill in better: onions, potatoes, carrots and tomatoes in pieces; bread, oil, sauces, milk and spices in %; meals counted for vegetables, pasta, rice, eggs and meat
- Items counted in % or meals only say "almost out" at their own low point, never earlier

## 1.2.1

- **Fixed:** adding a photo on Android always said "That photo couldn't be used". Photos from the gallery, Downloads and the camera now work, including JPEG, PNG, WebP and HEIC

## 1.2.0

- **New categories:** Vegetables, Fruit, Staples, Sauces & spreads, Dairy & eggs, Meat & protein, Bread & bakery, Spices, Snacks, Drinks, Personal care, Household and Other. Old ones are renamed automatically (Grains & flour → Staples, Fruit & veg → Vegetables, Toiletries → Personal care, Cleaning → Household)
- **Fills itself in:** type "Eggs" and it picks Dairy & eggs, counted in pieces, packs of 10; "Garlic sauce" goes to Sauces & spreads, "Face cream" to Personal care, and so on. Change anything you like
- **Not sure to buy again:** one tap on an item (or Not now → Not sure to buy again on the shopping list) keeps it off the shopping list, even when it runs out. These items have their own group at the bottom of the pantry until you switch it off

## 1.1.0

**New**
- Packs: count eggs in pieces and set "packs of 10". ＋ adds a whole pack, − takes one egg, and purchases can be entered in packs
- Change any amount at once: tap an item's amount (or "Change amount…") for −2, −1, +1, +2 or a typed number, then choose Used, Shared, Bought, or set what's left
- Shopping list: type anything at the top, even things that aren't in your pantry, and tick them off. Typing a pantry item's name marks that item instead
- "Not now" on the shopping list hides an item until you next buy it
- Search your pantry
- "Each − uses" per item, for example 0.5 kg of rice per meal
- To buy count on the tab

**Fixed**
- − on kilos or litres took a whole kilo; it now uses the item's amount (0.5 by default) and never more than what's left
- ＋ on rice added 1 kg instead of your usual bag; for kilos and litres it now adds the size you last bought
- Tapping − quickly could take stock below zero
- The weekly "used" total added packets and kilos together; tiles now show items used, times shared and items bought
- The shopping list estimate used the price per kg; it now uses what you usually pay
- Undoing ＋ now puts the item back on the shopping list
- Long lists with many photos could run out of memory on Android; photos are now shown as small cached copies
- iPhone: saving an item with "amount now" empty reset its stock to zero
- Purchases can no longer be dated in the future
- "Price & shop" from the shopping list now returns to the shopping list
- A warning when an item with the same name already exists

## 1.0.0

First release.

- Items with photo, category, unit (pieces, packets, kg, litres…) and how long they last
- Tap ＋ when you buy more, − when you use some, and Shared when you cook for friends
- Stock count, "running low" and "out" warnings, and an estimate of how many days are left
- Purchases with date, total or price per kg, shop (IKI, Norfa, Maxima, Lidl, Rimi, Pepco or your own) and a receipt photo
- Shopping list from items that are out, running low or marked "refill needed"
- Weekly summary: what you used and shared, what you bought, and spending by category
- Backup to a file that works on Android and iPhone
- Fully offline, with no internet permission on Android
