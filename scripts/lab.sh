#!/usr/bin/env bash
# Uses the app like a person would, in an emulator: taps, typing, voice fallback, dark mode, big text, restarts.
# Prints PASS/FAIL per check and saves screenshots to lab/. Run by .github/workflows/lab.yml.
set -uo pipefail

PKG=com.rachitratnammudaliar.kitchtally
OUT=lab
mkdir -p "$OUT"
FAILS=0
CHECKS=0

./gradlew --no-daemon -q installDebug

adb shell settings put global hide_error_dialogs 1 || true
adb shell am force-stop com.google.android.apps.nexuslauncher || true
sleep 15
adb logcat -c || true

dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml > /tmp/ui.xml 2>/dev/null; }
has() { dump; grep -qF -- "$1" /tmp/ui.xml; }
check() {
  CHECKS=$((CHECKS + 1))
  if has "$1"; then echo "PASS  $2"; else echo "FAIL  $2 (looked for: $1)"; FAILS=$((FAILS + 1)); fi
}
# Like check, but scrolls down (up to 5 times) to find it.
check_scroll() {
  CHECKS=$((CHECKS + 1))
  for _ in 1 2 3 4 5 6; do
    if has "$1"; then echo "PASS  $2"; return; fi
    adb shell input swipe 540 1700 540 900 400; sleep 1
  done
  echo "FAIL  $2 (looked for: $1)"; FAILS=$((FAILS + 1))
}
# Scrolls down until $1 is on screen (no check counted).
scroll_to() {
  for _ in 1 2 3 4 5 6; do has "$1" && return; adb shell input swipe 540 1700 540 900 400; sleep 1; done
}
check_not() {
  CHECKS=$((CHECKS + 1))
  if has "$1"; then echo "FAIL  $2 (still shows: $1)"; FAILS=$((FAILS + 1)); else echo "PASS  $2"; fi
}
# Taps the first element whose text or description contains $1 (the last match when $2 is "last").
tap() {
  dump
  local xy
  xy=$(python3 - "$1" "${2:-first}" <<'PY'
import re, sys
want, which = sys.argv[1], sys.argv[2]
xml = open('/tmp/ui.xml', encoding='utf-8', errors='ignore').read()
hits = []
for m in re.finditer(r'<node [^>]*>', xml):
    n = m.group(0)
    t = re.search(r' text="([^"]*)"', n); d = re.search(r' content-desc="([^"]*)"', n)
    label = (t.group(1) if t else '') + ' ' + (d.group(1) if d else '')
    b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n)
    if want in label and b:
        x1, y1, x2, y2 = map(int, b.groups())
        hits.append(((x1 + x2) // 2, (y1 + y2) // 2))
if hits:
    x, y = hits[-1] if which == 'last' else hits[0]
    print(x, y)
PY
)
  if [ -z "$xy" ]; then echo "  (could not find \"$1\" to tap)"; return 1; fi
  adb shell input tap $xy
  sleep 2
}
# Taps the first tick box on screen.
tap_checkbox() {
  dump
  local xy
  xy=$(python3 - <<'PY'
import re
xml = open('/tmp/ui.xml', encoding='utf-8', errors='ignore').read()
for m in re.finditer(r'<node [^>]*checkable="true"[^>]*>', xml):
    b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', m.group(0))
    if b:
        x1, y1, x2, y2 = map(int, b.groups()); print((x1 + x2) // 2, (y1 + y2) // 2); break
PY
)
  [ -n "$xy" ] && adb shell input tap $xy && sleep 2
}
# Taps the last tick box on screen (an item on To buy, not a typed note).
tap_last_checkbox() {
  dump
  local xy
  xy=$(python3 - <<'PY'
import re
xml = open('/tmp/ui.xml', encoding='utf-8', errors='ignore').read()
last = None
for m in re.finditer(r'<node [^>]*checkable="true"[^>]*>', xml):
    b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', m.group(0))
    if b:
        x1, y1, x2, y2 = map(int, b.groups()); last = ((x1 + x2) // 2, (y1 + y2) // 2)
if last: print(*last)
PY
)
  [ -n "$xy" ] && adb shell input tap $xy && sleep 2
}
# Holds the first element whose text contains $1 (long press).
hold() {
  dump
  local xy
  xy=$(python3 - "$1" <<'PY'
import re, sys
want = sys.argv[1]
xml = open('/tmp/ui.xml', encoding='utf-8', errors='ignore').read()
for m in re.finditer(r'<node [^>]*>', xml):
    n = m.group(0)
    t = re.search(r' text="([^"]*)"', n)
    b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n)
    if t and want in t.group(1) and b:
        x1, y1, x2, y2 = map(int, b.groups()); print((x1 + x2) // 2, (y1 + y2) // 2); break
PY
)
  if [ -z "$xy" ]; then echo "  (could not find \"$1\" to hold)"; return 1; fi
  adb shell input swipe $xy $xy 900
  sleep 2
}
# The top edge (y) of the first element whose text is exactly $1, or 99999.
ypos() {
  dump
  python3 - "$1" <<'PY'
import re, sys
want = sys.argv[1]
xml = open('/tmp/ui.xml', encoding='utf-8', errors='ignore').read()
for m in re.finditer(r'<node [^>]*>', xml):
    n = m.group(0)
    t = re.search(r' text="([^"]*)"', n)
    b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n)
    if t and t.group(1) == want and b:
        print(b.group(2)); break
else:
    print(99999)
PY
}
type_text() { adb shell input text "$(echo "$1" | sed 's/ /%s/g')"; sleep 1; }
shot() { adb exec-out screencap -p > "$OUT/$1.png"; }
open_app() {
  adb shell "am start -S -W -n $PKG/.MainActivity --ez kitchtally.demo true --es kitchtally.screen '$1'" >/dev/null
  sleep 6
}

echo "== 1. Fresh install with sample data: Pantry shows the two week numbers"
adb shell pm clear $PKG >/dev/null
open_app pantry
dump; tap "Got it" || true
check_not "Spent this week" "Spending isn't on the home screen"
check_not "Say it" "No mic button"
check "Available ·" "Pantry shows the Available view"
check_not "Running low" "No filter chips"
check_not "Use first" "No Use first box on Pantry"
shot 01-pantry
open_app pantry
adb shell input swipe 540 1400 540 1000 300; sleep 1
shot 01b-pantry-tiles

echo "== 2. Weekly: no Used today, two numbers, quick logs from sample data"
tap "Weekly"
check_not "Used today" "Used today is gone"
check "Spent this week" "Weekly shows Spent this week"
check "Quick logs" "Weekly lists quick logs"
check "Kebab after class" "Sample kebab is listed"
check "Groceries" "Spent splits groceries and quick logs"
check "Consumed this week" "Weekly shows Consumed this week"
check_scroll "Bought this week" "Weekly lists what was bought"
check_not "Long-lasting things" "No long-lasting list on Weekly"
check_not "Your week in short" "No week-in-short box"
shot 02-weekly

echo "== 3. Quick log from Weekly (a meal outside)"
open_app week
scroll_to "⚡ Quick logs"
tap "+ Log"
check "Quick log" "Quick log box opens from Weekly"
tap "What was it?"
type_text "Pizza outside"
tap "Cost"
type_text "7.20"
shot 03-quick-typed
check "Log it" "Keyboard is out of the way of Log it"
tap "Log it"
open_app week
check_scroll "Pizza outside" "Pizza shows on Weekly"
shot 04-weekly-after-pizza

echo "== 4. Edit a quick log, then delete and undo"
scroll_to "Pizza outside"
tap "Pizza outside"
check "Save" "Edit box opens"
tap "What was it?"
adb shell input keyevent KEYCODE_MOVE_END
type_text " with Ali"
tap "Save"
check "Pizza outside with Ali" "Edited note is saved"
tap "Pizza outside with Ali"
tap "Delete"
tap "Undo"
sleep 5
check "Pizza outside with Ali" "Undo brings it back"
tap "Pizza outside with Ali"
tap "Delete"
sleep 11
check_not "Pizza outside with Ali" "Deleted quick log is gone"

echo "== 5. Said 'ate 2 eggs': a use of Eggs, checked before saving"
open_app "log:ate 2 eggs"
check "Eggs" "Eggs is picked"
check "How many" "Amount box shows"
shot 05-heard-eggs
tap "Log it"
open_app week
check_scroll "Eggs" "Eggs use shows in this week"

echo "== 6. Said 'bought rice for 3 euros': a purchase with the price"
open_app "log:bought rice for 3 euros"
check "Basmati rice" "Buying Basmati rice"
check "Price paid" "Price box shows"
shot 06-heard-rice
tap "Log it"
open_app "item:5"
check_scroll "€3.00" "Rice purchase at 3.00 is in its history"

echo "== 7. Said 'shared half a packet of spaghetti with friends'"
open_app "log:shared half a packet of spaghetti with friends"
check "Spaghetti" "Spaghetti found"
tap "Log it"
open_app "item:9"
check_scroll "Shared" "Spaghetti shows the shared use"

echo "== 8. Something not in the pantry, no price"
open_app "log:random sandwich from a friend"
check "What was it?" "Unknown food becomes a quick log"
tap "Log it"
open_app week
check_scroll "Random sandwich" "Sandwich quick log shows on Weekly"
shot 08-weekly-sandwich

echo "== 9. Using an item with none left is blocked"
open_app "log:ate instant noodles"
check "Instant noodles" "Noodles found"
check "None left to use" "Says there are none left"
shot 09-none-left
tap "Cancel"

echo "== 11. Inventory: total worth, groups, filters"
open_app inventory
check "Estimated value of everything at home" "Inventory hero shows"
check "Long-lasting" "Long-lasting split shows"
check "Everyday" "Everyday split shows"
check "Basmati rice" "Rice is listed"
shot 11-inventory
tap "Everyday" last
check_not "Face cream" "Everyday hides long-lasting things"
shot 12-inventory-everyday
tap "Long-lasting" last
check "Face cream" "Face cream is long-lasting"
check_not "Tomatoes" "Tomatoes not in long-lasting"
tap "Face cream"
check "Face cream" "Tapping opens the item"
adb shell input keyevent KEYCODE_BACK; sleep 2

echo "== 12. Restart keeps everything"
adb shell am force-stop $PKG
open_app week
check_scroll "Random sandwich" "Quick log survives a restart"
check_not "Pizza outside with Ali" "Deleted one stays deleted"

echo "== 13. Dark mode and big text"
adb shell cmd uimode night yes; sleep 2
open_app inventory
shot 13-inventory-dark
open_app week
shot 14-weekly-dark
adb shell cmd uimode night no
adb shell settings put system font_scale 1.3; sleep 2
open_app pantry
check "Available ·" "Big text: Pantry still shows"
shot 15-pantry-big-text
open_app "log:kebab outside 6 euro 50"
shot 16-log-big-text
adb shell settings put system font_scale 1.0

echo "== 14. Other tabs still work"
open_app shopping; check "To buy" "To buy opens"
open_app recipes; sleep 1
open_app "item:6"; shot 17-item
open_app "edit:6"; shot 18-edit
open_app "buy:3:0"; shot 19-purchase


echo "== 15. Inventory money follows every change (fresh sample data)"
adb shell pm clear $PKG >/dev/null
open_app "inventory"
# Spaghetti: 2 packets bought for 1.58, 1 used, so 1 left = 0.79. Face cream: 12.90 bought, a quarter used costs 3.23, leaving 9.67.
# Round cumulative uses once, then subtract from the receipt. Three half packets cost 1.19 of 1.58.
check "€0.79" "Spaghetti, 1 packet left, is worth 0.79"
check_scroll "€9.67" "Face cream, three quarters left, is worth 9.67"
open_app "log:ate half a packet of spaghetti"
tap "Log it"
open_app "inventory"
check_scroll "€0.39" "Spaghetti remainder equals 1.58 minus 1.19"
check_not "€0.79" "The old 0.79 is gone"
open_app "log:bought 1 spaghetti for 0.79"
tap "Log it"
open_app "inventory"
check_scroll "€1.18" "Spaghetti after another packet equals 0.39 plus 0.79"
shot 20-inventory-after-changes

echo "== 16. A new item: no stock, no value, until it's bought"
open_app pantry
tap "Add item"
tap "Name"
type_text "Oats"
tap "Save"
sleep 2
open_app "inventory"
check_not "Oats" "Oats isn't in Inventory before buying"
open_app "log:bought 2 oats for 1.80"
check "Oats" "The new item is picked"
check "Price paid" "Price box for Oats"
tap "Log it"
open_app "inventory"
check "Oats" "Oats appears after buying"
check "€1.80" "Oats is worth what was paid"
open_app "log:ate 2 oats"
tap "Log it"
open_app "inventory"
check_not "Oats" "Used up, Oats leaves Inventory"

echo "== 17. Buying without saying a price uses the last price"
open_app "log:bought 3 tomatoes"
tap "Log it"
open_app "inventory"
check_scroll "Tomatoes" "Tomatoes listed"
shot 21-inventory-tomatoes

echo "== 18. Shopping list: tick and Done shopping adds to Inventory"
open_app shopping
check_scroll "Body wash" "Body wash is on To buy (marked refill)"
open_app shopping
shot 22-shopping
tap_checkbox
check "Done shopping" "Done shopping appears after ticking"
tap "Done shopping"
sleep 2
shot 23-after-shopping

echo "== 19. Pantry search and Out of stock"
open_app pantry
tap "Show"
check "All items" "View menu has three choices"
tap "Out of stock"
sleep 1
check "Out of stock ·" "Switched to Out of stock"
check "Instant noodles" "Noodles are out of stock"
check "Oats" "Used-up Oats is out of stock"
open_app pantry
tap "Search your pantry"
type_text "egg"
sleep 1
check "Eggs" "Search finds Eggs"
check_not "Basmati rice" "Search hides others"
shot 24-search

echo "== 20. Settings and the week"
open_app pantry
tap "Settings"
check "Look" "Settings opens"
shot 25-settings
adb shell input keyevent KEYCODE_BACK; sleep 2
open_app week
check "Spent this week" "Weekly works after all changes"
check_scroll "Oats" "Oats shows in the week's used list"
shot 26-week-end

echo "== 21. Bought something that isn't on To buy (noodles, on sale)"
adb shell pm clear $PKG >/dev/null
open_app shopping
check "Bought…" "To buy has Bought…"
check "Trip" "To buy has Shop trip"
tap "Bought…"
check "Usual buys" "Usual buys show"
shot 30-bought-dialog
tap "Search your items"
type_text "nood"
tap "Instant noodles"
tap "How many"
type_text "5"
tap "Price paid"
type_text "2.95"
tap "On sale"
shot 31-bought-filled
tap "Log purchase"
open_app inventory
check_scroll "Instant noodles" "Noodles now in Inventory"
check_scroll "€2.95" "Noodles worth what was paid"
open_app "item:16"
shot 32-noodles-item

echo "== 22. A brand-new item straight from Bought"
open_app shopping
tap "Bought…"
tap "Search your items"
type_text "Paneer"
shot 38-new-item-typed
tap "as a new item"
sleep 2
check "Paneer" "Paneer created and picked"
tap "Price paid"
type_text "3.49"
adb shell input keyevent KEYCODE_BACK; sleep 1
tap "Log purchase"
open_app inventory
check_scroll "€3.49" "Paneer worth 3.49"
check_scroll "Paneer" "Paneer in Inventory"

echo "== 23. Barcode: new code links once, then opens the item"
open_app "scan:4006381333931"
check "New barcode" "Unknown code asks which item"
shot 33-new-barcode
tap "Search your items"
type_text "Spag"
tap "Spaghetti"
check "This barcode will open Spaghetti" "Says it will link"
tap "Log purchase"
open_app "scan:4006381333931"
check "Bought something" "Known code opens Bought"
check "Spaghetti" "...for Spaghetti straight away"
check_not "New barcode" "Doesn't ask again"
shot 34-known-barcode
tap "Cancel"
open_app "scan:2001234012348"
check "weighing label" "Weighing label explained"
open_app "scan:12345"
check "isn't a product barcode" "Junk code explained"

echo "== 24. Shop trip with receipt check"
open_app trip
check "Shop trip" "Trip screen opens"
tap "Lidl"
tap "Search your items to add"
type_text "Eggs"
tap "Eggs" last
tap "How many"
type_text "10"
tap "Price paid"
type_text "2.89"
tap "Add" last
tap "Search your items to add"
type_text "Milk"
tap "Milk" last
tap "Price paid"
type_text "0.99"
tap "Add" last
check "2 things" "Two lines in the trip"
check "€3.88" "Trip total 3.88"
tap "Receipt total"
type_text "3.88"
check "Matches the receipt" "Receipt matches"
shot 35-trip-match
adb shell input keyevent KEYCODE_DEL; adb shell input keyevent KEYCODE_DEL; type_text "99"
check "less than the receipt" "Receipt difference warned"
shot 36-trip-diff
if adb shell dumpsys input_method | grep -F "mInputShown=true" >/dev/null; then adb shell input keyevent KEYCODE_BACK; sleep 1; fi
tap "Save"
sleep 2
open_app week
check_scroll "Eggs" "Trip purchases in the week"
shot 36-trip-saved

echo "== 25. Budget while ticking, purchase screen sale switch, widget actions"
open_app shopping
adb shell input swipe 540 1700 540 700 400; sleep 1
tap_last_checkbox
adb shell input swipe 540 700 540 1900 400; sleep 1
check_scroll "Ticked" "Ticked total shows"
shot 37-ticked
open_app "buy:6:0"
check_scroll "On sale" "Purchase screen has On sale"
open_app log
check "Quick log" "Quick log box opens"

echo "== 26. Got for free: many things at once, nothing spent"
open_app free
check "Got for free" "Free mode opens"
tap "Search your items to add"
type_text "Instant"
tap "Instant noodles" last
check "Worth about" "Asks what it's worth, not a price"
tap "How many"
type_text "5"
tap "Add" last
tap "Search your items to add"
type_text "Ketchup"
tap "as a new item"
sleep 2
tap "Worth about"
type_text "2.50"
tap "Add" last
check "2 things" "Two free things"
check "worth about €2.50" "Free trip shows what it's worth"
check "Nothing spent" "Says nothing spent"
shot 40-free-trip
tap "Save"
sleep 2
open_app inventory
check_not "got for free" "Inventory shows one total, no separate free line"
check_scroll "Ketchup" "Ketchup is in Inventory"
shot 41-inventory-free
open_app "item:16"
check_scroll "free" "Noodles history marks it free"
shot 42-noodles-free

echo "== 27. Voice: got for free"
open_app "log:got 6 eggs for free"
check "Eggs" "Eggs picked for a free one"
check "Worth about" "Asks worth for free"
tap "Log it"
open_app "item:10"
check_scroll "free" "Eggs history shows the free one"
shot 43-eggs-free

echo "== 28. To buy: typing finds your saved items (with their pictures)"
open_app shopping
tap "Add something to buy"
type_text "Ketch"
check "Ketchup" "Saved item suggested"
check "as a note" "Can still add as a note"
shot 44-tobuy-suggest
tap "Ketchup" last
check_not "as a note" "Suggestions close after adding"
adb shell input keyevent KEYCODE_BACK; sleep 1
shot 45-tobuy-after-add
check_scroll "Ketchup" "Ketchup is on the list"

echo "== 29. Thrown away has its own section"
open_app "log:the milk expired"
check "Why?" "Thrown away form"
check "Milk" "Milk picked"
check "Expired" "Reason picked"
tap "Log it"
open_app week
check_scroll "Thrown away" "Weekly has Thrown away"
check_scroll "Expired" "Shows why"
check "lost this week" "Shows what was lost"
shot 45-weekly-thrown
tap "+ Log" last
check "Thrown away" "Log opens straight on Thrown away"
tap "Which item?"
type_text "Bread"
tap "Bread" last
check "Why?" "Asks why it was thrown"
shot 46-throw-dialog
tap "Cancel"

echo "== 30. Medicine kit: paste a whole list, one value for the kit"
open_app addmany
check "Add many" "Add many opens"
tap "Whole kit is worth"
type_text "24.60"
tap "Paste your list"
type_text "Paracetamol, 20 tablets"; adb shell input keyevent 66
type_text "Ibuprofen, 10 tablets, 03/2027"; adb shell input keyevent 66
type_text "Plasters, 1 box"
check "3 things" "Three lines understood"
shot 50-add-many
tap "Add all"
sleep 2
open_app pantry
check "Medicine kit" "Kit shows as one tile"
check "3 of 3 in stock" "Kit tile counts what's inside"
check_not "Paracetamol" "Kit things aren't separate tiles"
shot 51-pantry-kit
tap "Medicine kit"
check "Whole kit is worth" "Kit page opens"
check "Paracetamol" "Kit page lists Paracetamol"
shot 52-kit-page
open_app inventory
check "Medical" "Inventory shows a Medical total"
check "Food" "Inventory shows a Food total"
check "€24.60" "Medical total is the kit value"
tap "Medical"
check_scroll "Medicine kit" "Medical shows the kit"
check "(kit)" "Kit counted at its own value"
check "in kit" "Things inside say in kit"
check_not "Basmati rice" "Medical hides food"
shot 53-inventory-kit
open_app week
check "Spent this week" "Weekly still fine"

echo "== 31. Your own order and hiding"
open_app pantry
hold "Face cream"
check "Move to the front" "Hold menu opens"
tap "Hide from Pantry"
sleep 1
check_not "Face cream" "Hidden from Pantry"
tap "Show"
tap "All items"
sleep 1
check_scroll "Face cream" "Still in All items"
open_app pantry
before=$(ypos "Basmati rice")
hold "Basmati rice"
tap "Move to the front"
sleep 2
after=$(ypos "Basmati rice")
CHECKS=$((CHECKS + 1)); if [ "$after" -lt "$before" ]; then echo "PASS  Basmati rice moved to the front ($before -> $after)"; else echo "FAIL  Basmati rice moved to the front ($before -> $after)"; FAILS=$((FAILS + 1)); fi
shot 54-order

echo "== 32. Brands inside an item"
open_app shopping
tap "Bought…"
tap "Search your items"
type_text "Instant"
tap "Instant noodles" last
tap "How many"
type_text "5"
tap "Price paid"
type_text "2.25"
adb shell input keyevent KEYCODE_BACK; sleep 1
tap "Brand or type"
type_text "Yippee"
adb shell input keyevent 66; sleep 1
tap "Log purchase"
tap "Bought…"
tap "Search your items"
type_text "Instant"
tap "Instant noodles" last
tap "How many"
type_text "4"
tap "Price paid"
type_text "3.60"
adb shell input keyevent KEYCODE_BACK; sleep 1
tap "Brand or type"
type_text "Maggi"
adb shell input keyevent 66; sleep 1
tap "Log purchase"
open_app "item:16"
check "By brand" "Item shows brands"
check "€0.45 per packet" "Yippee at 0.45 per packet"
check "€0.90 per packet" "Maggi at 0.90 per packet"
shot 55-brands
tap "− Used"
check "Which one did you use?" "Asks which brand"
tap "Maggi"
sleep 2
check "3 packets left" "Maggi went down by one"
shot 56-brand-used

echo "== 33. Fix with AI: paste change lines, check them, apply"
open_app aifix
check "Copy my pantry for AI" "Fix with AI opens"
tap "Paste the change lines"
type_text "SET Eggs = 3"; adb shell input keyevent 66
type_text "RENAME Spaghetti = Long pasta"; adb shell input keyevent 66
type_text "DELETE Bread"; adb shell input keyevent 66
type_text "USED Nothing here = 2"
adb shell input keyevent KEYCODE_BACK; sleep 1
check "Eggs: set to 3" "Set line understood"
check "Rename Spaghetti to Long pasta" "Rename line understood"
check "Deletes are off until you tick them" "Delete waits for a tick"
check "Skipped" "Unknown item is skipped"
check "Nothing here: used 2" "Skipped line names what it looked for"
check "Apply 2" "Only the safe changes are ticked"
shot 57-ai-fix
tap "Apply 2"
check "2 changes made" "Changes applied"
open_app pantry
check_scroll "Long pasta" "Renamed item on Pantry"
open_app "item:1"
check "Bread" "Delete didn't happen without a tick"

echo "== 34. Weekly: bought and consumed lists with values; brand in the log box"
open_app week
check "Consumed this week" "Consumed total on top"
check_scroll "Consumed this week" "Consumed list title"
check_scroll "Used " "Consumed rows say what was used"
shot 58-weekly-lists
open_app week
check "+ Add" "Bought this week has + Add"
tap "+ Add"
check "Bought something" "+ Add opens Bought"
adb shell input keyevent KEYCODE_BACK; sleep 1; adb shell input keyevent KEYCODE_BACK; sleep 1
open_app "log:bought 1 packet instant noodles"
check "Maggi" "Brand chips in the log box"
tap "Maggi"
tap "Log it"
sleep 2
open_app week
check_scroll "Maggi" "Bought row shows the brand"
shot 59-weekly-brand

if adb logcat -d | grep -q "FATAL EXCEPTION"; then
  adb logcat -d | grep -B2 -A30 "FATAL EXCEPTION" | head -120 | tee "$OUT/crash.txt"
  echo "FAIL  The app crashed"
  FAILS=$((FAILS + 1))
fi
echo "== $((CHECKS - FAILS)) of $CHECKS checks passed, $FAILS failed"
if (( FAILS > 0 )); then exit 1; fi
exit 0
