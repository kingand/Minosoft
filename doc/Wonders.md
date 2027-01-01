# Wonders

Wonders are small surprises that appear while playing. They were added in this fork and are not part of the original Minosoft.

![Wonders](img/wonders.png)  
Pigs, a friendly dragon, a cheetah and the superhero cape

## What can happen

| Wonder      | What it does                                                                                        | If you come close                             |
|-------------|-----------------------------------------------------------------------------------------------------|-----------------------------------------------|
| Rainbow     | Appears in the sky. It also shows up when the rain stops                                            |                                               |
| Unicorn     | Gallops by with a rainbow trail                                                                     | Stands on its hind legs, hearts               |
| Butterflies | A colorful swarm flies around you                                                                   |                                               |
| Pigs        | A mother takes her piglets for a walk                                                               | The piglets grow wings and fly                |
| Dinosaur    | A T-rex stomps by and roars                                                                         | Dances                                        |
| Dragon      | A friendly dragon circles above you, breathes rainbow fire and comes down to say hello              | Hearts                                        |
| Cheetah     | Runs to you. Races around you when you sprint                                                       | Races around you                              |
| Superhero   | A star falls from the sky                                                                           | You get a cape and can run fast and jump high |

Nothing here can hurt the player or change the world.

## When does it happen

- The first wonder appears within the first minute, the next ones after a break of a few minutes. There is never more than one at a time.
- Magical wonders (rainbow, unicorn, butterflies, pigs) and adventures (dinosaur, dragon, cheetah, superhero) take turns. Every wonder is shown before one of the same group repeats.
- You need to be outside. Nothing appears in caves, buildings, the nether or the end.
- Press `F7` to see the next one immediately.

## Dialogue

The unicorn, pigs, dinosaur, dragon and cheetah talk in the chat. They react if you jump, sneak, sprint, fly, place or break a block, and they talk about the night and the rain.
Those that walk also copy your jumps, and the dragon does a roll.

All lines are written in advance in [dialogue.json](/src/main/resources/assets/minosoft/wonder/dialogue.json). Nothing is generated while playing and nothing is sent to anybody.
To change what they say, edit that file. `{block}` is replaced with the name of the block that was placed or broken.

## Settings

They are in the `wonder` section of the rendering profile:

| Name       | Description                                      |
|------------|--------------------------------------------------|
| `enabled`  | Turns all wonders on or off                      |
| `dialogue` | Turns the dialogue on or off                     |
| `minPause` | Shortest break between two wonders, in seconds   |
| `maxPause` | Longest break between two wonders, in seconds    |

## Servers

Everything is only visible to you, the server does not know about it. The superhero changes how fast you move, which a server would see as cheating. That is why it only appears in local worlds.

## Adding a wonder

1. Create a class in `gui/rendering/wonder/types` that extends `Wonder`, or `VisitorWonder` for a creature that walks to the player.
2. Draw it with boxes on the `WonderCanvas`, see `gui/rendering/wonder/model` for examples.
3. Add it to `WonderTypes`.
4. If it talks, add its lines to `dialogue.json`.

`WonderTest` checks that every wonder is visible and ends by itself, `DialogueTest` checks that every creature has lines for all topics.
