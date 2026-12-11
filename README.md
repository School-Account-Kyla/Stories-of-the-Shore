# Stories of the Shore

A text-based, choose-your-own-adventure game written in Java using Swing.

You play as **Elias Navarro**, a retired investigative reporter whose quiet life by the sea is disturbed when a mysterious factory down the coast starts leaking something into the water. Your choices decide whether you expose the truth or get caught trying.

## Features

- Branching story with multiple choices per scene
- Multiple endings (for example: *Clean Water*, *Behind Bars*, *Caught on Camera*)
- Typewriter-style text effect (click, or press Space/Enter, to skip ahead)
- Scene images that change with the story
- Game-state tracking: day counter, evidence, allies, a hidden "heat" level, and story flags
- 3 save slots, with Save, Load, and Return to Menu buttons

## Group Members

- Cainday, Kyla Louren
- Ganchoon, Kevin Martin
- Montaño, Kraven

## Data Structures and Algorithms Used

| Concept | Where it is used |
|---|---|
| `HashMap<String, BufferedImage>` | Image cache, so each scene image is loaded only once |
| Arrays (`String[]`, `File[]`) | Pending choice buttons per scene and the 3 save-file slots |
| `Properties` (key-value storage) | Saving and loading game state to disk |
| State machine (`position` string + flags) | Moves the story between scenes based on the player's choice |
| Counters and boolean flags | Tracks heat, actions taken, evidence, allies, and other story progress |
| Timer-based character-by-character output | Typewriter text effect with pauses on punctuation |
| Conditional branching | Decides which ending the player reaches |

## Requirements

- **Java JDK 11 or newer** (JDK 17 or later recommended)
- No external libraries or dependencies. Only the Java standard library (Swing/AWT) is used.
- Recommended IDE: IntelliJ IDEA

## Project Structure

```
Stories-of-the-Shore/
├── src/
│   └── Main.java            # Game logic, UI, and story scenes
├── images/                  # Scene images (start.jpg, beach.jpg, breakin.png, placeholder.jpg)
├── README.md
└── .gitignore
```

> Scene images are loaded from the `/images/` path, so keep that folder where the project expects it (on the classpath / marked as a resources root).

## How to Run

### In IntelliJ IDEA

1. Clone the repository:
   **File → New → Project from Version Control**, then paste the repository URL.
2. Make sure a JDK is selected under **File → Project Structure → Project SDK**.
3. Make sure the `images` folder is available on the classpath. If images don't appear, right-click the folder that contains `images` and choose **Mark Directory as → Resources Root**.
4. Open `src/Main.java` and click the green **Run** button next to `main`.

### From the command line

```bash
git clone <your-repository-url>
cd Stories-of-the-Shore
javac -d out src/*.java
cp -r images out/        # on Windows: xcopy images out\images /E /I
java -cp out Main
```

## How to Play

1. Click **Start** on the title screen.
2. Read each scene, then click one of the choices to decide what Elias does.
3. Click on the text, or press Space or Enter, while it is being typed to skip the animation.
4. Use the bar at the top to **Save**, **Load**, or return to the **main menu** at any time.
5. Gather evidence, rally the villagers, and meet your ally before the final showdown. Reckless actions draw attention from the factory and can lead to a bad ending.

## Save Files

Saves are written to your user folder (for example `C:\Users\<name>\sots_save_1.properties`). They are created at runtime and are not part of this repository.

## Notes

- No passwords, API keys, or personal information are stored in this project.
