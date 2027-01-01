# SapphireLogic for Fabric

[中文](Compatibility.md) · [Supported versions](../versions/README.md) · [Test setup](../src/compatTest/README.md)

Install Fabric API for your Minecraft version and choose **one** SapphireLogic JAR. Basic includes circuits, the assembly bench, the tape reader, the adjustable delay and memory cells. Combined adds the Resonance dimension, machinery and power. SapphireLogic 1.21.1 supports both editions on all six listed Minecraft versions. Back up existing worlds before upgrading. Keep using Combined for a world that already contains the Resonance.

[Download SapphireLogic 1.21.1 for Fabric](https://github.com/Windy-Field/SapphireLogic/releases/tag/v1.21.1) · [Choose a JAR by Minecraft version](../README.md#安装与版本)

**Upgrading from 0.4.0 or earlier**

Back up your world and record the endpoints of any old Signal Terminals. The terminals and their suspended cables have been removed. Reconnect those endpoints with a continuous line of Four-Bit Signal Posts. Use a converter to drive a redstone lamp from a sapphire circuit.

Select **English (US)** in Minecraft. A server can host players who use different languages. Machine displays, computer labels, guardian activation hints and journals follow each player's language. Only original tutorial signs are removed when older Resonance chunks load. A short activation hint appears above the hotbar until the guardian wakes. Existing signs and books saved as plain text keep their original wording. The author line in new journals includes both languages.

## Playing together

Use the same Minecraft version, SapphireLogic edition and mod build on the server and on every client. Each player can choose their own language. Choose Combined to play in the Resonance.

At a shared assembly bench, each player's recipe and ingredients stay in their own window. Closing it returns their unused materials. A tape reader has one physical tape and one playhead. Anyone using that machine sees the same playback. Only the player who starts a changing tape earns the playback advancement.

Walk through the altar together, even if you started from different gates. Each traveler has a separate charge and return point. Lifts remember each player's last choice at up to 64 controllers. A wired destination takes priority, and only one car travels in a shaft at a time.

| [Copper Knight](screenshots/multiplayer/knight.png) | [Pendulum Colossus](screenshots/multiplayer/colossus.png) | [Signalman](screenshots/multiplayer/signalman.png) |
| --- | --- | --- |
| Draw the knight onto a cable while a partner switches it on. | Store an attack at a lit console. Strike together on the silent fourth beat. | Call out the letter and let one player send it. Two simultaneous replies interfere. |

Each arena has one guardian with a shared health bar. The Signalman's 15 damage per round is a team limit. After 18 rounds the SOS phase begins automatically with 120 health and no per-round cap. Each living participant still in the arena earns the challenge. The guardian drops one set of rewards. Spectators sit out. When Survival or Adventure players are present, Creative observers stay off the target and reward lists.

## Advancements and commands

Obtain a sapphire and press `L` to see the 14 circuit advancements. The Combined Edition adds 12 more for the Resonance. Assemble all seven gate types, play a tape with both punched and unpunched beats, or inspect a four-bit register holding `1101` from clock to reset.

[![Four Bits of Bad Luck awarded after inspecting a register](screenshots/progress/thirteen-en.png)](screenshots/progress/thirteen-en.png)

Seven entries use the purple challenge frame. Complete **Certified Gatekeeper** or **Four Bits of Bad Luck** for 50 XP each. **Can I Expense This?** and **Cloud Computing** are worth 75 XP each. Defeat the Copper Knight and the Pendulum Colossus for **Watt a Knight!** and **Clean Its Clock**. Complete either ending at the Last Station for **That’s All, Dots!**. Each of these three challenges awards 100 XP.

Use an empty hand on a cell to read its inputs and stored value. Registers up to 16 bits also show a decimal value. Longer rows show the 16 bits nearest the selected cell. Sneak-use a seam to join or split. If only one side fits, you can aim at the center.

In the Resonance, try `/locate structure sapphirelogic:tide_court`. On Minecraft 1.18.2, omit `structure` and use `/locate sapphirelogic:tide_court`. Creative players with permission can use `/function sapphirelogic:land`, `sapphirelogic:enter`, `sapphirelogic:computer` and `sapphirelogic:leave`. Only naturally generated structures count toward exploration advancements.

On your first visit to the teaching court, stay at the arrival point while the area loads. Earlier versions place the circuit in batches. When the deck is ready, the game moves you to the controls. Players share construction progress.

## The Last Station

In the Resonance, use `/locate structure sapphirelogic:last_station` to find a naturally generated station. On 1.18.2, use `/locate sapphirelogic:last_station`. Approach the Signalman on the lower level, or use an amethyst shard in Creative. It stays dormant on Peaceful. There is no spawn egg or summon option.

Face the office and take either lift or staircase. Four consecutive lights mark the dash. Match the machine’s eight lights to a station and press its gold button within 16 seconds.

| Station | Call | Signal |
| --- | --- | --- |
| Left | D · dash dot dot | `11110101` |
| Rear | R · dot dash dot | `10111101` |
| Right | U · dot dot dash | `10101111` |

A matching reply opens the chest plates. Step to the copper edge and attack in melee. The party can deal up to 15 damage per round. If the plates close after 7 damage, deal the remaining 8 on the next opening. Expect a fresh call after 6 seconds of evasion.

Watch the wrists lift. Both grapnels fire together and arrive in 1.1 seconds. One aims at your feet and the other cuts off your path. Change direction once they launch. A catch pulls you in for 6 damage, followed by 2 more after half a second and another 2 after a second. Move sideways more than 2.5 blocks or get behind cover to break free.

Salvos launch every 6 to 8 seconds and land in 1.5 seconds. Dots scatter and dashes form lines. Up to three exposed players each get one pair of guided missiles. One cyan sight follows your feet. The other reads the movement of the first and aims ahead. Both lock after half a second. Turn away in the final second. Fixed shots and the two grapnels stay at their usual counts. A single salvo can only hurt you once, even in overlapping blasts.

After 18 rounds the eyes flash SOS in red. Two center lights mark a dot, and all eight lights mark a dash. The core stays exposed. The remaining 120 health takes all normal attacks without the per-round cap. Finish the fight or check the office beneath R. Punch the eighth hole in the A tape from the manifest chest and play it at 10 ticks per beat. Both endings count for the same challenge.

## SapphireLogic Field Guide

Place one sapphire and one book in any two crafting slots. Hold the guide and right-click to open it. Pausing a demonstration keeps it paused as you turn pages, change chapters or look up an item. Select **Play** or press Space to resume.

The Basic guide has 23 pages. Combined has 50, including a working example of the calculator display. For division, read the quotient to the left of the colon and the remainder to the right. For example, `5 ÷ 6` displays `00 : 05`.

[![Division on the lamp display](screenshots/handbook/division-en.png)](screenshots/handbook/division-en.png)

## Sapphire Delay

Look in **Sapphire Circuits** beside the Amethyst Oscillator. The Tape Reader and Punched Tape are on the next row. The Block of Sapphire sits beside the Insulating Cover because it supplies a constant signal.

At a crafting table, put an amethyst shard in the top center, a copper wire between two sapphire contacts in the middle row, and three stone blocks across the bottom.

Connect the input to the copper contact at the back. The blue contact at the front sends the signal onward. Right-click with an empty hand to add one game tick. Sneak and right-click to subtract one. From the initial setting of 1, a single step back takes you to 20.

Both edges of a pulse move by the same amount. At a delay of 14, a four-tick pulse still lasts four ticks. Delays in series add up. A 5-tick delay followed by a 9-tick delay gives the same result.

[Four delays set to 1, 8, 14, and 20 ticks](screenshots/delay.png) · [The same circuit during a four-tick pulse](screenshots/delay-pulse.png)

In the second image, the second wire has gone dark, but its lamp is still glowing. Only the third wire is carrying a signal. The pulse has yet to reach the fourth output.

## Live wires

Exposed live sapphire dust deals 1 damage on contact and every 10 game ticks after that. Armor, Protection enchantments and Resistance cannot reduce the damage. The blue lightning icon marks an 8% slowdown. Shocks can be fatal and do not knock you back.

Each iron or copper armor piece adds 8% to the damage. A full set, including a mixed set, takes 1.32 damage per hit. Iron golems take the same amount. Leather boots prevent shocks even when the other three pieces are metal.

Craft one leather and one glass pane in any two slots for four **Insulating Covers**. Use a cover on sapphire dust to make it safe to cross. The cover is one eighth of a block high. The wire underneath still carries its signal. Use sapphire dust on the top face to lay a second, isolated wire in the same block. Sneak and use an empty hand to remove it.

Pick Block selects the cover on a covered wire. On a bare wire it selects sapphire dust. Removing the upper dust or the cover scatters fragments of that material.

## Four-bit signal posts

Craft two fine copper wires, one sapphire contact and one insulating cover into four posts. Run a continuous row between the undersides of two codecs. Set the first to encode and leave the second on decode. Add the lit numbers on a post to read the value. A lit 4 and 1 mean 5.

Use an empty hand on a free face to turn a post, or sneak and use it to read the value. For a direct dust line, use the same color of dust once on the input end and twice on the output end. A third click returns the end to its regular socket. Redstone keeps its strength. Sapphire carries an on/off signal. Adjacent rows remain isolated.

## Circuit challenges

In the Resonance, look for an **Induction Forge** in Copperleaf Slopes, Verdigris Flats or Shattered Spires. Both the glass vault and the open foundry measure 55 × 56 blocks. Follow the paired diamonds in the middle or the winding tracks on either side to a control panel.

On Easy, Normal or Hard, place one Sapphire Dust on the exposed chiseled copper in front of any panel. Press the blue button on that panel’s right to wake the knight. You only need to repair one gap to start. Break a cover to expose the wire where you want the knight to step.

Each panel in a newly generated forge has its own timer under the glass floor. Pressing blue sets the main memory cell. A clock drives a three-bit counter. At seven, two AND gates reset the cell. Its output stays high for 200 game ticks, or 10 seconds at normal speed. Orange resets it early. Existing forges keep their original foundations and timing.

The copper bulbs above the panels show which panels you can select. Switching panels cuts the previous circuit. Each panel can be used once per round. Choose a different panel to start the next round. The orange button on the left cuts all power without restoring a turn.

Face the panels from the entrance. Each side panel lights its own far corner and the diamond by the entrance. The center panel lights the far diamond and both corners by the entrance. Four OR gates and three XOR gates route the signal. With all three gaps repaired, the side panels light 166 of the 438 wire blocks and the center panel lights 213.

The original wires are fixed, even with the power off. You can remove their covers. Cut power to pick up wire you added or swap a gate in a copper socket. The central junction is fixed. The forge starts with 435 wire blocks. The shared limit of 440 allows for three repairs and two spares. The timers below the floor do not use this allowance. Picking up dust frees a slot. Replacing it uses the same slot. Removing a cover leaves the count unchanged.

The **Copper Knight** has 180 health and only takes damage from live, exposed dust. Each shock deals 3 damage. Wear leather boots and stand on the wire. When the orange trail appears, move aside. The knight charges to your previous position and steps away from live wire after a shock. A pillar stops the charge. Leave the red circle before the shield comes down. The knight can then step around the pillar and aim again.

The Copper Knight's purple bar has 30 segments. Two shocks remove one segment.

Right-click the **Pendulum Colossus** in the **Clock Court** with an amethyst shard. You keep the shard. The colossus stays asleep on Peaceful. The clock advances one marker per attack. Step off the blue diagonal, jump over the golden wave and move out of the violet circle. Each beat lasts 32 ticks, falling to 24 at the start of the next round after half health.

At a lit station, press the button on gold before the blow lands. The memory cell catches one attack per round. It returns on the silent fourth beat for 18 damage. The colossus has 200 health and ignores ranged attacks. Melee uses normal Minecraft damage and hurt cooldowns. The counter still deals 18 damage separately. On beat three, look for violet marks under up to three players. A single hammer blow only hurts each player once. The court is protected. Its wiring is ready to use.

The purple bar has four segments. At 150, 100 and 50 health, the colossus calls four to six Clockwork Soldiers in solo play. With two or more fighters it doubles the roll to 8, 10 or 12. The court holds up to six soldiers solo or twelve in a group. Watch for sparks on the outer ring before the first chime. When the soldiers raise their forks, you have 10 ticks to step back. Leather boots block the shock.

The tape dropped by the colossus repeats three beats on and one off. At ten ticks per beat, it drives the resonator's lens recipe.

### Arena ownership

Each naturally generated arena has one guardian. Only that guardian can use its machinery, call reinforcements or award loot and experience. Spawn eggs, dispensers and summon commands cannot add a second guardian to the arena. Outside, use an amethyst shard on a practice colossus or lure a practice knight onto live, uncovered wire.

If an older world contains duplicates, the game pauses conflicting guardians. An administrator standing inside the arena can use `/sapphirearena inspect` to check their UUIDs. Use `/sapphirearena bind <UUID>` only to resolve an unclaimed legacy arena. After the original guardian is gone, `/sapphirearena reset` starts a fresh fight without rebuilding the floor.

## Connecting redstone devices

Pistons, iron doors and hoppers can connect directly to sapphire dust. A redstone lamp stays dark even when the dust beside it lights up. Redstone lamps, repeaters, comparators and other devices named for redstone need a redstone signal.

Place a signal bridge between the dust and the lamp. Point the redstone output toward the lamp and use the bridge with an empty hand to switch to sapphire input.

## Read a signal

Install [Jade](https://modrinth.com/mod/jade) on your client and point at a block. You can turn each group of readouts on or off in Jade.

![A memory cell holding a high output after its input has gone low](screenshots/compat/jade-en.png)

The data wire in front of the player is off, yet the lamp stays on. The cell is holding **Q = 1**. **CLK** shows the last sampled clock level. The left end of a register takes the clock and the right end takes reset. Each bit has its own data input at the back and output at the front. Adjacent cells stay independent until you sneak and use their shared edge with an empty hand.

| Point at | What Jade shows |
| --- | --- |
| Sapphire Dust or a gate | Signal level or output |
| Amethyst Oscillator | Running state, period and frequency |
| Sapphire Delay | Delay in game ticks |
| Tape Reader | Current step and output, or an empty reader |
| Signal Bridge or Sapphire Codec | Signal strength and its four binary digits |
| Shaft-driven machine | Direction of rotation, stopped drive or incomplete structure |
| Crystal Resonator | Waiting for input, receiving a signal or matching the rhythm |

## Build a memory cell

Choose **JEI**, **REI** or **EMI** and install its dependencies for your version. On 26.4 use EMI Port Forward for EMI. The viewer is optional on the client. A dedicated server can run without it.

1. Open a Sapphire Assembly Bench. Look up **Sapphire Memory Cell** in the viewer.
2. Use the transfer button to fill one batch with two Sapphire Dust, three Fine Copper Wire and four Sapphire Contacts. If materials are missing, or an output is waiting, the bench leaves the slots and selection unchanged.
3. Press **Build**. The **Circuit** button opens the latch diagram. **Table** shows the truth table.

| Assembly | Circuit |
| --- | --- |
| ![Memory cell assembly in English](screenshots/compat/bench-en.png) | ![Two latches and the reset line](screenshots/compat/diagram-en.png) |

A rising edge copies **D** to **Q**. Changing D while CLK stays high leaves Q unchanged. **RST = 1** clears the stored bit even during a clock edge. With or without Jade, use the cell with an empty hand to check the register width and the current bit.

## Process materials in Combined

Search by product or check the uses of an ingredient. The Rotary Mill and Crystal Resonator pages show the actual ingredients, quantities and timing. Supply these machines by hand or hopper. The assembly transfer button applies only to the bench.

| Rotary Mill | Crystal Resonator |
| --- | --- |
| ![Rotary Mill recipes with processing time](screenshots/compat/mill-en.png) | ![Crystal Resonator recipes with the required pulse pattern](screenshots/compat/resonator-en.png) |

A rotating shaft lets the mill turn one sapphire into six Sapphire Dust in 100 ticks. You can also mill wheat into flour and bake it in a furnace or smoker.

Run Sapphire Dust from an oscillator to either side of the resonator. Load one item, then sneak and use the oscillator with an empty hand to start it. **Repeat the entire cycle three times.** You only need one signal source.

| Input | Signal for one cycle | Output |
| --- | --- | --- |
| Amethyst Shard | 10 ticks on, 10 off | Resonant Wafer |
| Sapphire | 5 ticks on, 5 off | Resonant Sapphire |
| Glass Pane | 30 ticks on, 10 off | Resonant Lens |

For glass, loop `1101 1101` in a tape reader at ten ticks per step. The last high bit joins the next two high bits across the loop boundary.

## Read signs and journals

The copper chest at an Overworld sanctuary contains a Resonance Core Fragment and a journal called **The Missing Beat**. Its second and third pages show how to craft the core and oscillator. Fit the core in the middle of the sanctuary, place the oscillator on the polished deepslate next to it and stand on the core for four pulses. To return, find the altar west of the stone bridge in Echo Vale.

| Waterworks sign | Sanctuary journal |
| --- | --- |
| ![Starting the resonator at the waterworks](screenshots/compat/sign-en.png) | ![First page of The Missing Beat](screenshots/compat/journal-en.png) |

## Use materials from other mods

| Item tag | What it does |
| --- | --- |
| `#c:gems/sapphire` | Accepts other sapphires in the mill and resonator, including Tech Reborn gems |
| `#c:wires/copper` | Allows mixed copper wire in Sapphire Dynamo, Sapphire Motor and Sapphire Cell recipes, including wire from Energized Power |
| `#c:flours` and `#c:flours/wheat` | Exposes Wheat Flour to other recipes that use these tags |

The assembly bench still requires Fine Copper Wire. Villager trades still use SapphireLogic gems. To connect an external power network, use a cable compatible with the energy API.

Modpack authors can append item IDs to `sapphirelogic_resonance:mill/sapphire`, `sapphirelogic_resonance:resonator/sapphire` or `sapphirelogic_resonance:power/copper_wire`. Preserve the existing tag values. If one item would match two different processes in the same machine, that machine rejects it and the viewer leaves it out.

**Known issue on 26.4** — Jade 26.4.3 may log a missing `REICompat` plugin when paired with REI 26.4.827. Jade readouts, REI categories and bench transfer passed our tests. Use REI's own controls to look up recipes.
