# SapphireLogic Field Guide

## 01 Getting started

### 01.01 First circuit

Sapphire dust carries an on or off signal. Place a sapphire lever and an indicator lamp on the ground, then lay a continuous line of dust between them.

**Gap in the line**

The dust beside the lamp is dark. Connect the missing tile so the lever can reach it.

**Lever off**

Even the first tile is dark. Turn the lever on, then follow the lit dust to find the break.

**After wiring**

Use the lever to control the lamp. Powered dust glows bright blue and turns dark blue again when the power goes off.

**Connected**

The signal reaches the lamp. As long as the chunks stay loaded, a longer line still carries a full 1.

**Power loss**

The lamp still glows for a moment.

**Afterglow**

Dust goes dark immediately. A lamp takes another four ticks to turn off, so watch the dust when checking fast pulses.

### 01.02 Mining and grinding

Mine either kind of sapphire ore with an iron pickaxe or better. A plain pickaxe drops one gem per block. Fortune can yield more.

**Hand grinding**

One ore gives one gem with a plain iron pick. Craft that gem into four dust.

---

Nine gems make a block that can be unpacked again.

---

Save a few whole gems for the village market.

**Silk Touch**

Silk Touch keeps the block intact. A furnace or blast furnace gives one gem per ore block.

**Alternative recipe**

Place an amethyst shard and redstone dust in any two slots. The two sapphire dust you get are enough to test a short line.

### 01.03 Wire and contacts

A sapphire contact needs fine copper wire and sapphire dust. Both the wire and the contact fit the inventory crafting grid.

**Making wire**

The ingots must touch in the same row. Keep one coil for the contact and save the others for assembly.

**Crafting switches**

Craft the contact with a lever to make a sapphire lever. A stone button works the same way.

### 01.04 Power sources

A lever, a button and a block of sapphire can all power the same line. The difference is how long the signal lasts.

**Sapphire lever**

Use a lever for a hallway light. It stays on until you flip it again.

**Sapphire button**

The button stays on for 20 ticks, about one second at normal speed. It switches itself off.

**Block of sapphire**

Fill a crafting table with nine sapphires to make a constant source. Unpack it later and all nine gems come back.

### 01.05 Sapphire torch

A sapphire torch normally stays lit. Power its supporting block to turn it off. This reverses the action of a switch.

**Torch on**

Feed the lever into a support block. Place a torch on it and run a separate line from the torch to the lamp. With the lever off, the lamp stays on.

**Torch off**

The torch inverts its input. If the lamp flickers, check whether the output loops back into the input.

## 02 Wiring and redstone

### 02.01 Four-bit signal posts

To carry four signals along a single row of blocks, place a sapphire codec at each end. Join their undersides with signal posts.

**Input**

Use the left codec with an empty hand to switch it to encoding. Its 1 and 4 ports are on, so the posts carry 5.

**Output**

Place the posts one block at a time. Leave the right codec in decoding mode. Its 1 and 4 lamps light up.

**A gap in the line**

Remove the middle post. The lamps go out. Replace it with the sockets lined up and the lamps come back on.

### 02.02 Signal colors

Sapphire and redstone dust stay separate. Pistons and iron doors accept sapphire signals, but redstone devices need redstone power.

**Isolation**

The lever is on, but only the sapphire dust lights up. Replace the redstone dust at the end with a redstone lamp and the lamp stays dark too.

**Adding a signal bridge**

Use the bridge empty-handed to select sapphire input. Connect the blue end to the dust and face the red end toward the lamp.

**Hopper lock**

A hopper takes a sapphire signal directly. While the line is on, it pauses transfers. Turn the lever off to resume feeding the machine.

### 02.03 Using signal posts

Two copper wires, a sapphire contact and an insulating cover make four posts. Each post has just two sockets, so rows can run side by side.

**Turning a corner**

With one end connected, use an empty hand on another face to turn the free socket. Point it up and stack another post to reach the next floor.

**Reading the line**

Add the lit numbers on a post. Here, 4 and 1 make 5. You can also sneak and use the post with an empty hand to read the total.

**Sapphire ends**

For a single line, use sapphire dust once on the left post for input and twice on the right for output. The arrows show the signal direction.

**Redstone ends**

Redstone works the same way. A strength of 13 at the input gives 13 on the first dust at the output. Match both colors. Use the same dust a third time to clear the fitting.

### 02.04 Signal bridge

Connect redstone at the back and sapphire at the front. Empty-hand use reverses the bridge. Here two bridges return the signal to redstone.

**One-bit conversion**

Every positive strength becomes 1, which converts back to 15. To keep the value 13, link two codecs with signal posts.

## 03 Assembly and logic

### 03.01 Assembly bench

The bench makes gates, converters and memory cells. For a two-input gate, load two dust, one coil and three contacts from top to bottom.

**Two inputs**

A and B pick the gate family. Y inverts it. With A and B off, flipping Y changes AND to NAND.

**Single input**

NOT has one input, so two contacts are enough. Take the output before switching recipes. A placed gate uses real inputs.

### 03.02 Logic gates

**Two-input gates**

Connect A and B to the two sides of the gate and run a line from the front output Y to a lamp. Keep the input lines separate.

**AND**

Both levers must be on. Either player can turn the lamp off.

**OR**

Either lever is enough. The lamp goes dark only when both are off.

**XOR**

Exactly one lever must be on. Turn both on and the lamp goes dark.

**NAND**

NAND inverts AND. Only two active levers make the lamp go dark.

**NOR**

The lamp lights only when both levers are off. Either active input makes the output zero.

**XNOR**

The inputs must agree. Both off works just as well as both on.

**Wiring a NOT gate**

A NOT gate reads the back and sends the opposite signal out of the front. Connect dust directly to both ends.

**NOT**

Switch the lever on and the output goes low. Switch it off and the output goes high.

### 03.03 Crossed signals

An extra strip of dust joins the inputs. When lever A is on, the signal travels across the link and reaches both inputs.

**Linked inputs**

The cross-link joins the paths. Power from A can reach B even while its own lever is off.

**Separate inputs**

B now stays at zero. Leave a gap around bends. At a crossing, separate the two lines with an insulating cover.

## 04 Clocks and tape

### 04.01 Amethyst oscillator

The oscillator sends a repeating pulse through its blue end. Sneak-use it empty-handed to start or stop it. Use it normally to change the period.

**Cycle length**

Both halves last equally long. Going from 20 to 40 ticks doubles both the on time and the off time.

**Fast pulses**

The lamp glows for four ticks after power drops. Short gaps can look continuous. Watch the dust instead.

### 04.02 Punching tape

The tape reader divides a sheet into eight beats. Insert paper, punch the slots and press Play. The head moves from left to right and the signal leaves the front.

**Reading and looping**

A hole sends 1. A blank sends 0. Adjacent holes stay high together. The in-game reader loops from the eighth beat back to the first.

### 04.03 Sapphire delay

Run dust into the copper contact at the back. The number on top shows how many ticks the signal takes to reach the blue contact at the front.

**Setting the delay**

The delay starts at one tick. Right-click with an empty hand to add a tick, or sneak and right-click to subtract one. One step below 1 takes you to 20.

**Button release**

A sapphire button stays down for 20 ticks. With a 20-tick delay, the wire on the right lights up just as the button springs back. It stays lit for a second.

**Repeating pulses**

The wire repeats the same four ticks on, four ticks off, starting 14 ticks later. The lamp stays lit because its four-tick afterglow lasts until the next pulse.

## 05 Memory and bits

### 05.01 Memory cell

A memory cell stores one bit. Connect data to D at the back and a lamp to Q in front. The clock CLK is on the left and reset RST on the right.

**Rising edge**

D decides what to store. CLK decides when. Switch the clock on to copy this bit into Q.

**Write complete**

Changing D while CLK is high leaves Q unchanged. Switch the clock off and on to store a new value.

**Hold**

The cell samples D only as the clock rises. Moving D back and forth while CLK stays high leaves Q unchanged.

**Reset priority**

While RST is on, the clock cannot write. Release reset, then take CLK from 0 to 1.

**Reset released**

The clock was already high when reset was released. Switch it off and on to write D.

### 05.02 Four-bit register

Place four cells facing the same way. Sneak-use a seam with empty hands. Tap the center if only one side can join.

**Control terminals**

Each cell has its own data and output. Straight parallel dust lines can touch. Separate them before bending.

**After writing**

Use any cell with an empty hand to read 1101 as 13. Change D while CLK stays high. The lamps hold until the next rising edge.

**Register reset**

Reset enters at the far right. Release it and wait for the next rising edge.

### 05.03 Four-bit codec

Connect redstone below and sapphire on the four sides. Front, left, back and right represent 8, 4, 2 and 1. Add the lit weights to read the strength.

**Top display**

The display uses a single digit, so 10 through 15 appear as A through F. Use the codec empty-handed to encode the four side inputs back into redstone.

## 06 Recipes and add-ons

### 06.01 Substitutions

Some recipes accept sapphire dust or a sapphire torch in place of their redstone counterparts. Keep the other ingredients and their positions unchanged.

**Piston**

Follow the normal recipe and swap only the dust. Dispensers work the same way. The item and yield stay the same.

**Lamp**

Surround glowstone on the four sides with sapphire dust for a sapphire lamp. Use all redstone for a redstone lamp. Do not mix the dusts.

**Repeaters and comparators**

Repeaters and comparators still need redstone torches. An existing recipe keeps its own result.

**Brewing stand**

At a vanilla brewing step that calls for redstone dust, use sapphire dust instead. Keep the other ingredients and order unchanged.

### 06.02 Recipe transfer

With JEI, REI or EMI, open a recipe from the bench and use the plus button to fill one batch. A memory cell takes two dust, three coils and four contacts.

**Missing materials**

Nothing moves while an ingredient is missing. Gather two dust, three wire and four contacts.

**Ready**

The plus button selects the page and fills one batch, counting anything already in the slots.

**Transfer complete**

Check the selected product and counts. Only Build actually crafts the cell.

**Assembly complete**

The output locks the recipe until collected. Without a viewer, use the bench's material list to load it by hand.

### 06.03 Circuit readouts

The center crystal shows the stored bit. Lit means 1 and dark means 0. The cell can still hold 1 after the data line goes low.

**Jade overlay**

With Jade you can see the saved bit and the sampled clock. Point at an oscillator to read its period and frequency.

**Empty hand**

Without Jade, use the cell empty-handed to see the register width and the stored bit.

**/sapphirelogic config**

Use this command or Mod Menu. Enable common tags and save to see which groups an item belongs to.

### 06.04 Wire safety

Live sapphire dust slows you by 8% without knocking you back. Stay on the wire and it shocks you again every 10 game ticks.

**Bare wire**

Each shock costs half a heart before metal bonuses. Armor, Protection and Resistance cannot reduce the damage. Shocks can kill.

**Metal armor**

Each iron or copper piece adds 8% damage. Mix the two freely. Four pieces add 32%, the same bonus an iron golem takes.

**Boots**

Leather boots prevent both damage and slowing from sapphire dust. You can still wear metal armor in the other three slots.

**Covers**

Craft four covers from one glass pane and one leather. The cover is one eighth of a block high. It fits over the wire without cutting the signal.

**Removal**

Sneak and use an empty hand to lift the cover. Mining the wire drops both items. Put on leather boots before uncovering live dust.

### 06.05 Wire crossings

Two lines can cross at the same height. An insulating cover gives each line two sides of the block and keeps their signals apart.

**Laying wire**

Lay sapphire dust, fit a cover, then use sapphire dust on top. If the lower wire already has two ends, the upper wire takes the other two.

**Crossing**

The lower line runs left to right. The upper line runs front to back. Try the two levers. Each lights only its own lamp.

**Two bends**

Both wires can turn in one block. Sneak and use dust on a corner to bend the upper wire, or on an edge to run it straight.

**Redstone**

Redstone dust on top loses one signal level as usual. The cover only protects the lower line. Live sapphire dust on top can still shock you.

**Removal**

Sneak and use an empty hand to lift the upper dust, then the cover. Until the cover comes off, the lower wire keeps its two connections.

## 07 Altars and villages

### 07.01 Altar repair

Look for four green-topped pillars in Overworld plains, forests or savannas. Follow the steps to a copper chest holding a core fragment and a journal.

**Core recipe**

Put the fragment in the center, sapphires in the corners, amethyst shards above and below, and contacts at the sides.

**Oscillator**

Put one amethyst oscillator on any polished deepslate tile beside the core. It can face any direction.

**Charging**

Stepping off interrupts the charge. If nothing happens, use the core empty-handed to check for missing pieces.

**Return altar**

Remember the stone bridge. Stand on the altar west of it to return near your original entrance.

### 07.02 Home altar

Recover the resonance core with a pickaxe and rebuild the entrance at home. The altar needs only a three-by-three base. Leave the pillars and steps behind.

**Base**

Weathered and waxed cut copper both work. Fit the core in the center and leave two clear blocks above it.

**Torches**

Place a sapphire torch on each corner. If one goes dark, look for a signal powering its support.

**Oscillator**

Set one oscillator on a stone edge. Leave the stairway and pillars at the old site.

### 07.03 Echo Village

A stone bridge spans the river in Echo Vale. The lodge and return altar lie west of the bridge, the mill to the east. Follow the path south to the farm.

**Mill**

Follow the boardwalk to the mill. Feed the mill by the window, then take the back stairs to the miller's note.

**Deer lodge**

Head west to the lodge. Bring whole sapphires to the clockmaker for contacts or a tape reader.

**Return altar**

Stand on the core to go home. If the old exit is blocked, the game tries your Overworld spawn and then the world spawn.

**Tower**

Climb for a view of the valley. Follow the southern path to the fisher, farmer and weaver.

### 07.04 Village trades

Villagers pay in sapphires for their supplies. Spend whole gems on tools and parts. Ground dust has no trade value.

**Miller · 18 wheat**

Six honeycombs work too. Spend gems on a spyglass for distant landmarks.

**Clockmaker · 8 amethyst shards**

Ten lapis lazuli work too. Look for fine wire, contacts and the tape reader.

**Valley Farmer · 20 carrots**

You can also bring 22 potatoes or 15 beetroots. Buy bone meal for new plants.

**River Fisher · 8 raw cod**

Six raw salmon also work. A spruce boat makes it easier to look for otters along the river.

**Indigo Weaver · 12 white wool**

Eighteen string work too. Turn windplumes into wool or amber reeds into string.

**Restocking**

Villagers restock at their own workstations up to twice per local day. Restore the matching block and keep a path open.

## 08 Biomes and wildlife

### 08.01 Biomes

The Resonance has thirteen biomes. Amber reeds for water wheels grow near water, while windplumes for lifts grow on high ground.

**Echo Vale**

Find the mill and lodge on opposite banks of the stone bridge.

**Sapphire Meadow**

Bring an amethyst shard to lead a crystal stag toward a live wire.

**Verdant Forest**

Raise a lantern for moths and check the shore for otters.

**Verdigris Flats**

Carry a copper ingot for copperbacks. Listen for bells in dark clearings.

**Copperleaf Slopes**

Find the Loom House. Its journal explains the four rows of levers at the Arithmetic Court.

**Chiming Stone Forest**

Look for the Three-Bell Tower. The duty roster explains single stepping.

**White Lotus Shoals**

Find the tide weir by the pier. Compare the four gauges from shortest to tallest.

**Silent Caves**

Sneak past chime bats in the dark. A solid wall can stop a sound wave.

**Shattered Spires**

Watch for chime rams and copperbacks on the slope. Listen before entering the dark.

**Still Sea**

Follow the shore with raw fish to find reed otters.

**Dusk Bell Grove**

Ripe dusk bells glow. Replant them in the shade.

**Amber Fen**

Look for amber reeds by water. Wheels and sluices need them.

**Wind-Carved Terraces**

Look for windplumes on bright high ground. Watch for a kite spreading its wings in the dark.

### 08.02 Harvesting

Use a mature plant empty-handed to harvest one item and let it regrow. To transplant it, dig up the whole plant and place it on grass, dirt or moss.

**Dusk Bell**

Dusk bells like shade. Use them in a resonator or turn them into purple dye.

**Amber Reed**

It grows faster near water or in rain. Two reeds make string. Save some for wheels and sluices.

**Windplume**

Grow in light. Open sky at Y 77 or higher speeds growth. Four make white wool. Save some for a lift.

### 08.03 Wildlife

**Crystal Stag**

Crystal stags roam Sapphire Meadow and the Verdant Forest. Hold an amethyst shard to lead one up to a sapphire wire.

**Observation**

The antlers respond to nearby powered sapphire dust.

**Hold amethyst**

Lead the stag beside powered sapphire dust. Its antlers light up. Redstone dust has no such effect.

**Copperback Beetle**

A copperback beetle follows a copper ingot. It can stay on a pressure plate and keep a lamp lit.

**Observation**

In Echo Vale, redstone lamps sit below the pressure plates on the right bank.

**Hold a copper ingot**

Guide it onto a pressure plate with copper. Use it empty-handed to make it stay, then use it again to release it.

**Lantern Moth**

Lantern moths gather around either kind of lantern. Hold one in your main hand or off hand.

**Observation**

Bring a lantern within twelve blocks of the moth.

**Raise a lantern**

Raise a lantern or soul lantern within 12 blocks. The moth circles you until you put it away.

**Chime Ram**

A chime ram warns of nearby threats with its bell. Use wheat to lead one home.

**Observation**

A glowing bell indicates a nearby monster.

**Hold wheat**

It follows wheat. If the bell on its neck glows and rings, check for nearby monsters.

**Reed Otter**

Reed otters live along the White Lotus Shoals and the Still Sea. After feeding one, wait by the water for its gift.

**Observation**

Raw cod and raw salmon both work.

**Feed raw fish**

Give raw cod or salmon by the water. It brings back two clay balls or a prismarine shard. Wait 2,400 ticks before feeding again.

**Dusk Bell Finch**

Dusk bell finches hover over dusk bells. When several are close together, they prefer unripe plants.

**Observation**

Dusk bells grow in shade. Leave young flowers for the birds to pollinate.

**Watch it pollinate**

It favors unripe dusk bells. With mob griefing disabled, the bird cannot advance the plant's growth.

**Reedback Turtle**

Reedback turtles live in Amber Fen. A brush lets you harvest the reeds growing on their shells.

**Observation**

Hold an amber reed to guide the turtle ashore.

**Brush the shell**

Lure it with amber reed. Brush the shell for one reed and wait 4,800 ticks before brushing again. It retreats into its shell when attacked.

### 08.04 Hostile mobs

**Gale Kite**

Gale kites hunt in dark areas of the Wind-Carved Terraces. They spread their wings and aim before diving.

**Observation**

The kite cannot turn during the dive. Leave room to step sideways.

**Sidestep the dive**

It locks onto your position, then dives along that line 22 ticks later. Move sideways.

**Chime Bat**

Chime bats track footsteps in the dark. Listen for their charge and use nearby rock as cover.

**Observation**

Sneaking more than three blocks away can keep you unnoticed.

**Take cover**

Sneak more than three blocks away to avoid detection. During its 16-tick charge, sidestep or shelter behind a solid wall.

**Copper Bell Sentinel**

Copper bell sentinels patrol Verdigris Flats and the Copperleaf Slopes after dark. They raise a hammer up close and charge an arc at range.

**Observation**

A ranged arc can jump between up to three different targets.

**Back away**

A close bell warns of a hammer strike in 12 ticks. At range, spread more than 4.5 blocks apart so the arc cannot jump between you.

**Clockwork Soldier**

Clockwork soldiers patrol open ground in the Chiming Stone Forest and Verdigris Flats at night. Watch for the winding key to spin faster.

**Observation**

The soldier stops and raises its electric forks. You have 10 ticks to step back before it discharges.

**Leather boots**

A hit deals 2 shock damage. Iron and copper armor increase the damage. Leather boots protect you just as they do on live wires.

## 09 Waterworks

### 09.01 Water wheels

Flowing water turns the wheel. Place the axle across the channel. Run a straight shaft from the hub to a side bearing on the mill at the same height.

**Small wheel**

Leave only water or air around the hub. The drive reaches up to 16 blocks on each side, counting mills and dynamos.

**Mill wheel**

Surround a small wheel with eight logs. Allow 13 × 13 blocks and 3 deep. Let water fall on the buckets at one side.

**Stopped shaft**

Check for flowing water and a clear rim. If two wheels share the shaft, make sure they do not push against one another.

### 09.02 Rotary mill

Once the shaft turns, use an ingredient on the mill. Collect the output empty-handed. Milling one wheat takes 40 ticks, about two seconds.

**Hopper access**

Hoppers can automate both sides of the process. Power the mill to pause it. The shaft keeps turning and progress is saved.

**Baking bread**

One flour bakes into one loaf. Add fuel and allow 200 ticks in a furnace or 100 in a smoker.

**Grinding sapphires**

Hand grinding gives four, the mill gives six. To keep a gem for trade, sneak-use empty-handed before milling finishes.

### 09.03 Mechanical sluice

Center the sluice in a five-block beam and extend each end two blocks down. The shutters fit the three-block-wide, two-block-high opening.

**Manual opening**

Losing power restores the manual setting. Use the controller empty-handed to change it.

**Manual closing**

Keep source water upstream. A downstream source can drive the wheel even with the shutters closed.

**Signal control**

Remove power to restore the position you set by hand.

**Obstruction**

Players, animals, boats or blocks can obstruct the gate. Clear the opening before closing it.

## 10 Power and lifts

### 10.01 Generation and storage

A water wheel drives a dynamo. Carry the charge in a sapphire cell to a motor, then run a mill far from the nearest stream.

**Shaft connection**

The sides take a shaft. The front signal shows rotation. A cell or the rear contacts carry energy.

**Charged cell**

A full cell holds 8,000 E. Use it on a motor to transfer the charge.

**Motor idle**

The energy is stored. A steady signal above or below starts the motor and its side shafts.

**Motor running**

At 8 E per tick, the motor runs for 1,000 ticks, about 50 seconds per full cell. Switching off preserves the rest.

### 10.02 Grid connections

On both the dynamo and the motor, shafts attach at the sides, energy passes through the rear contacts and the front signal indicates motion.

**Energy transfer**

Put rear ports face to face, or connect them with compatible cable. Tech Reborn and Energized Power cables work here.

**Running signal**

When the dynamo stops, its light goes out even if energy remains. Use a comparator to read the stored amount.

**Winding wire**

You can mix common copper wires when crafting motors, dynamos and cells. For a power network you still need compatible cable.

### 10.03 Resonance lift

Align the 5 × 5 landings. Face each controller the same way. Sneak and right-click with an empty hand to set your own floor. Right-click again to ride.

**Landing layout**

Use glass for the middle nine tiles and amethyst under the center. Wired corners override your choice. Power 8, 4 and 1 for floor 13.

**Floor 13**

Build the landing first. Stand on the controller and send a rising edge. A steady signal will not repeat. Wait for the car to dock before calling it again.

## 11 Crystal processing

### 11.01 Crystal resonator

The resonator processes materials to a pulse pattern. Wire the oscillator to one side. Leave the other clear since either live side keeps the crystal lit.

**Matched cycles**

Light means the signal arrived. This material needs three consecutive cycles of {period} ticks each.

**Missed cycle**

This item needs a {period}-tick period. Retune and start again. A missed cycle leaves the ingredient in place.

**Finished output**

Three cycles matched. Use an empty hand to collect, or feed from above or the side and extract below.

### 11.02 Resonant lens

Glass panes need 30 ticks on and 10 off. A normal oscillator splits the period evenly, so use a tape reader set to 10 ticks per beat.

**20 on, 20 off**

A clock splits each cycle evenly. The total is right, but it needs one more high beat per cycle. Punch slots 4 and 8.

**Cyclic pattern**

Every blank must be followed by three holes. At the end of the tape, continue counting from the first slot.

**Ring tape**

The tape loops. Its last hole joins the first two, giving three high beats. After three complete cycles the pane becomes a resonant lens.

**Other valid patterns**

A shifted pattern also works if three high beats always precede one low. Connect the reader to the side and wait for three complete cycles.

### 11.03 Crystal uses

Wafers, gems and lenses go back into circuit recipes. Make your first oscillator with an amethyst shard. A wafer makes two at a time.

**Two oscillators**

Keep wire, dust and wire in the middle and stone across the bottom. Replace the top shard with a wafer for two oscillators.

**Two lamps**

Use a resonant lens and a resonant sapphire. Fill two more slots with glowstone dust. The arrangement does not matter.

## 12 Ruins and computing

### 12.01 Field sites

The Three-Bell Tower, Loom House and Tide Weir each hold a clue. Visit them in any order.

**Three-Bell Tower**

Ring the bells and read the roster. At the court, turn Auto off and use Step to execute one line at a time.

**Loom House**

Read Six Holes. The first two bits select an operation and the last four give a number. Copy the sample onto the court's levers.

**Tide Weir**

The gauges from shortest to tallest mean 1, 2, 4 and 8. Add the lit values to interpret the four lamps at the broken ring.

### 12.02 Relay and observatory

At Tide Station 13, the south relay and east observatory use different gates. Repair the white channel with sapphire dust and compare the lamps.

**Wire repair**

While the gap remains, A cannot reach the gate. Repair it before comparing the two sites.

**South relay · AND**

Both levers must be on. Carry the same switch positions over to the observatory.

**Observatory · XOR**

Exactly one input lights the test lamp. With both levers on, the two sites show opposite results.

### 12.03 Archive windows

The north wall of the West Archive holds four rows of windows, one letter per row. Read from top to bottom. Lit is 1, dark is 0. Ignore the brass bars.

**Reading the windows**

Only the 64 and 8 windows are lit in the first row. Add them and look up the letter in the journal.

**Decoding**

Look up this number in the journal's letter table. Change rows to see which windows move.

**Revealed word · HELP**

Each row holds a letter. Read them from the top down and you get a call for help.

### 12.04 Broken ring

Each lever by the ring controls a bit. Face the ring and use the weights beside the floor lamps to enter station number 13.

**Below target**

Try the largest weight that fits the gap. If it is already on, try a different combination.

**Above target**

Switch off the excess weight to bring the sum down to the station number.

**Reply chest**

Look for the reply chest to the right. Bring the tape back to the workshop to make a resonant lens.

### 12.05 Decimal calculator

Climb down either ladder at the control deck. Below the three rows of digits, the last row reads sin, C, 0, = and cos.

**Input**

Press 1, then 2. The top row shows 12. Each number can have two digits. To repeat a digit, wait for its button to pop back out.

**Add**

Enter 12 + 34 and press =. The lower row shows 46. A negative difference lights the minus sign on the left. Press C before the next calculation.

**Multiply**

The circuit multiplies 12 by 16, 4, 2 and 1 in parallel. Together they make 12 × 23. When the side lamps go out, read 276.

**Divide**

17 ÷ 5 gives 03 : 02. The quotient is on the left and the remainder on the right. For 5 ÷ 6, 00 : 05 means 0 with 5 left over. Dividing by zero lights an E.

**Square**

Enter 12, press x² and then = to get 144. The multiplier uses 12 for both inputs.

**Root**

Press √, then 20 and =. Since 4² is 16 and 5² is 25, the integer root is 4. Subtract 16 from 20 to get the remainder, also 4.

**Trig**

Press sin, 3, 0 and = to get 0.50. Try cos with 60 for the same result. Both keys take whole degrees from 0 to 90. Other angles give E.

### 12.06 Four-bit programs

On the upper deck, four rows of levers store the program. Two bits choose an operation and four give its number. Turn off Auto, then press Step to run the marked row.

**Ready**

The prefix 00 means load. The last four bits, 0101, mean 5. Step to put it on the display.

**Load 5**

The display is 05. The next prefix 01 means add, so add 6 to 5.

**Add 6**

5 plus 6 gives 11, or 1011 in binary. The next row takes the XOR of 1011 and 0100.

**XOR 4**

All four positions differ, giving 1111 or 15. The last operation is subtraction.

**Subtract and halt**

The star marks a halt. Change the last bit of the last row, then run it again and compare the answers.

### 12.07 Sky Dock

Follow the ropes beneath the striped balloon to the Sky Dock. Each sapphire lamp on the deck has its own lever.

**Beacon Ray**

With both lamps off, the ray glides between the mooring lines.

**Left lamp**

Switch on the left lamp. The pale blue markings on the ray's fins glow as it swims toward the light.

**Right lamp**

Turn off the left lamp and light the one on the right. Watch the ray cross the deck.

**Lights out**

The lamp stays lit for four ticks after you flip the lever. The fins glow for another second as the ray returns to its berth.

### 12.08 Pendulum Colossus

The colossus has 200 health. Three chimes lead into a silent fourth beat. Each beat lasts 32 ticks. At half health, the next round speeds up to 24 ticks per beat.

**Wake**

Right-click the colossus with an amethyst shard to start the fight. You keep the shard. It stays asleep on Peaceful.

**Dial**

The lit marker moves one place clockwise as each attack begins. The first chime sends a surge between the two lit stations. Step off the blue diagonal.

**Dodge**

Jump over the golden wave after the second chime. Violet marks lock onto up to three positions. Step clear before the third chime.

**Store**

At a lit station, press the button on gold before a hit. The cell stores one blow per round. Its lamp stays on after the button pops up.

**Return**

On beat four the lights go out. Your stored blow deals 18 damage and stops the pendulum. The next round uses the other diagonal.

**Melee**

Melee hits use normal damage and hurt cooldowns. Counters deal an extra 18. Ranged attacks fail, and the court is protected.

**Troops**

At 150, 100 and 50 health, watch for sparks. Expect 4 to 6 soldiers solo, or 8, 10 or 12 in a group. Make room for the next wave.

**Tape**

Set the tape reader to ten ticks per beat. The tape from the colossus repeats three beats on and one off, the pattern for a resonant lens.

### 12.09 Copper Knight

Only electric shocks hurt the Copper Knight. It has 180 health. Power any one panel on the far wall to wake it. It stays asleep on Peaceful.

**Start**

Put one Sapphire Dust on the exposed chiseled copper in front of a panel. Press the blue button on its right to start the fight.

**Gates**

Press orange to cut power. You can then pick up added dust or swap a gate. The three repairs leave room for two more wires.

**Covers**

Strike an original wire to lift its cover. The wire itself stays fixed. Covered wires protect both you and the knight from shocks.

**Zones**

A side panel lights its own far zone and the diamond by the entrance. The center panel lights the far diamond and both entrance wings.

**Switch**

Power lasts up to 10 seconds. Choose a lit panel to switch circuits. Use each panel once per round. Start the next round on a different one.

**Timer**

Look through the glass floor. Three cells count in binary, with weights of 4, 2 and 1. At 7, two AND gates cut power after 200 ticks.

**Rush**

Wear leather boots on live, bare dust. Step aside at the orange line. A pillar stops a charge, but the knight can circle around it.

**Shock**

Two shocks take one segment off the bar, 3 health per hit. The knight steps away. Lure it back or power another line.

**Shield**

Leave the red circle before the shield lands. At half health the knight gives less warning before a charge.

### 12.10 The Signalman

Approach the machine at the Last Station. Match its eight lights to a panel above a gold button. Use the lift with an empty hand.

**Left · D**

Dash dot dot. Four lights come first. Press D within 16 seconds. The circuit sends all eight beats at 10 ticks each.

**Rear · R**

Dot dash dot. Four lights in the middle. Watch both wrists. One hook aims at you, one cuts you off. Strafe to break free before the next squeeze.

**Right · U**

Dot dot dash. Four lights at the end. Cross the high bridge to get back to D. A fresh call can come from any of the three stations.

**Open armor**

Wait at the copper rim. A reply opens the armor. Strike within 5 seconds. Deal 15 damage per round for 18 rounds. Partial hits carry over.

**Salvo**

Salvos fire every 6–8s. Dots scatter, dashes line up. Up to three players get a pair each. One tracks, one leads. Turn in the last second.

**SOS**

The two center lights signal a dot. All eight signal a dash. At 120 health all attacks work without a cap. Read the manifest below R.
