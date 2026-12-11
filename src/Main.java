import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import javax.imageio.ImageIO;
import javax.swing.*;


public class Main {

    JFrame window;
    Container con;

    JPanel choiceButtonPanel;
    ImagePanel imagePanel;
    JLabel nameLabel;
    JLabel statusLabel;
    JTextArea mainTextArea;

    JButton startButton, continueButton, quitButton;
    JButton choice1, choice2, choice3, choice4;

    Font titleFont = new Font("Times New Roman", Font.BOLD, 64);
    Font normalFont = new Font("Times New Roman", Font.PLAIN, 22);
    Font nameFont = new Font("Times New Roman", Font.BOLD, 24);
    Font smallFont = new Font("Times New Roman", Font.PLAIN, 18);

    //game state
    String position = "start";
    int heat = 0;
    int actions = 0;
    boolean hasEvidence = false;
    boolean allyMade = false;
    boolean didCommunity = false;
    boolean didMara = false;
    boolean didBreakIn = false;


    String lastNote = "";

    //typewriter effect
    static final int TYPE_DELAY = 20;          // ms per normal character
    static final int TYPE_DELAY_COMMA = 110;   // ms pause after , ; :
    static final int TYPE_DELAY_STOP = 260;    // ms pause after . ! ?
    javax.swing.Timer typeTimer;
    String fullText = "";
    int charIndex = 0;
    String[] pendingChoices = new String[4];
    MouseAdapter skipListener = new MouseAdapter() {
        @Override
        public void mousePressed(MouseEvent e) {
            skipTyping();
        }
    };

    //save slot
    static final int MAX_SLOTS = 3;
    static final File[] SAVE_FILES = new File[MAX_SLOTS];
    static {
        for (int i = 0; i < MAX_SLOTS; i++) {
            SAVE_FILES[i] = new File(System.getProperty("user.home"),
                    "sots_save_" + (i + 1) + ".properties");
        }
    }

    Map<String, BufferedImage> imageCache = new HashMap<>();

    TitleScreenHandler tsHandler = new TitleScreenHandler();
    ChoiceHandler choiceHandler = new ChoiceHandler();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main());
    }

    public Main() {
        window = new JFrame("Stories of the Shore");
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setSize(1000, 700);
        window.setMinimumSize(new Dimension(500, 500));
        window.setLocationRelativeTo(null);

        con = window.getContentPane();
        con.setBackground(Color.BLACK);

        // Space or Enter also skips the typewriter effect
        InputMap im = window.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = window.getRootPane().getActionMap();
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "skipTyping");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "skipTyping");
        am.put("skipTyping", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                skipTyping();
            }
        });

        createTitleScreen();
        window.setVisible(true);
    }

    //title screen
    public void createTitleScreen() {
        stopTyping();
        con.removeAll();
        con.setLayout(new BorderLayout());

        JPanel titleScreen = new JPanel(new GridBagLayout());
        titleScreen.setBackground(Color.BLACK);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.insets = new Insets(15, 20, 15, 20);

        JLabel title = new JLabel("Stories of the Shore");
        title.setForeground(Color.WHITE);
        title.setFont(titleFont);
        gbc.gridy = 0;
        titleScreen.add(title, gbc);

        startButton = new JButton("START");
        styleButton(startButton);
        startButton.setHorizontalAlignment(SwingConstants.CENTER);
        startButton.setActionCommand("start");
        startButton.addActionListener(tsHandler);
        gbc.gridy = 1;
        titleScreen.add(startButton, gbc);

        continueButton = new JButton("CONTINUE");
        styleButton(continueButton);
        continueButton.setHorizontalAlignment(SwingConstants.CENTER);
        continueButton.setActionCommand("continue");
        continueButton.addActionListener(tsHandler);
        if (!anySaveExists()) {
            continueButton.setEnabled(false);
            continueButton.setForeground(Color.DARK_GRAY);
        }
        gbc.gridy = 2;
        titleScreen.add(continueButton, gbc);

        quitButton = new JButton("QUIT");
        styleButton(quitButton);
        quitButton.setHorizontalAlignment(SwingConstants.CENTER);
        quitButton.setActionCommand("quit");
        quitButton.addActionListener(tsHandler);
        gbc.gridy = 3;
        titleScreen.add(quitButton, gbc);

        con.add(titleScreen, BorderLayout.CENTER);
        con.revalidate();
        con.repaint();
    }
    //game screen
    public void createGameScreen() {
        stopTyping();
        con.removeAll();
        con.setLayout(new BorderLayout());

//HUD and save/load/menu
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(Color.BLACK);

        statusLabel = new JLabel("");
        statusLabel.setForeground(new Color(120, 220, 150));
        statusLabel.setFont(smallFont);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(8, 25, 0, 0));
        topBar.add(statusLabel, BorderLayout.WEST);

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 8));
        buttonBar.setBackground(Color.BLACK);

        JButton saveButton = new JButton("[ Save ]");
        styleButton(saveButton);
        saveButton.setFont(smallFont);
        saveButton.addActionListener(e -> {
            int slot = pickSlot(true);
            if (slot >= 0 && saveGame(slot)) {
                JOptionPane.showMessageDialog(window, "Saved to Slot " + (slot + 1) + "!");
            }
        });

        JButton loadButton = new JButton("[ Load ]");
        styleButton(loadButton);
        loadButton.setFont(smallFont);
        loadButton.addActionListener(e -> {
            if (!anySaveExists()) {
                JOptionPane.showMessageDialog(window, "No saved games yet.");
                return;
            }
            int slot = pickSlot(false);
            if (slot >= 0 && loadGame(slot)) {
                createGameScreen();
                goToScene(position);
            }
        });

        JButton menuButton = new JButton("[ Main Menu ]");
        styleButton(menuButton);
        menuButton.setFont(smallFont);
        menuButton.addActionListener(e -> {
            int answer = JOptionPane.showConfirmDialog(
                    window,
                    "Return to the main menu?\nUnsaved progress will be lost.",
                    "Main Menu",
                    JOptionPane.YES_NO_OPTION
            );
            if (answer == JOptionPane.YES_OPTION) {
                createTitleScreen();
            }
        });

        buttonBar.add(saveButton);
        buttonBar.add(loadButton);
        buttonBar.add(menuButton);
        topBar.add(buttonBar, BorderLayout.EAST);
        con.add(topBar, BorderLayout.NORTH);

        // ---- Image area ----
        imagePanel = new ImagePanel();
        imagePanel.addMouseListener(skipListener);
        con.add(imagePanel, BorderLayout.CENTER);

        // ---- Bottom area ----
        JPanel bottomPanel = new JPanel(new BorderLayout(0, 5));
        bottomPanel.setBackground(Color.BLACK);

        JPanel namePanel = new JPanel(new BorderLayout());
        namePanel.setBackground(Color.BLACK);
        namePanel.setBorder(BorderFactory.createEmptyBorder(5, 25, 0, 25));
        nameLabel = new JLabel("Narrator");
        nameLabel.setForeground(Color.WHITE);
        nameLabel.setFont(nameFont);
        namePanel.add(nameLabel, BorderLayout.CENTER);
        bottomPanel.add(namePanel, BorderLayout.NORTH);

        mainTextArea = new JTextArea();
        mainTextArea.setBackground(Color.BLACK);
        mainTextArea.setForeground(Color.WHITE);
        mainTextArea.setFont(normalFont);
        mainTextArea.setLineWrap(true);
        mainTextArea.setWrapStyleWord(true);
        mainTextArea.setEditable(false);
        mainTextArea.setFocusable(false);
        mainTextArea.setMargin(new Insets(10, 10, 10, 10));
        mainTextArea.addMouseListener(skipListener);

        JScrollPane scrollPane = new JScrollPane(mainTextArea);
        scrollPane.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));
        scrollPane.getViewport().setBackground(Color.BLACK);
        scrollPane.setPreferredSize(new Dimension(100, 190));
        scrollPane.addMouseListener(skipListener);

        JPanel dialogueContainer = new JPanel(new BorderLayout());
        dialogueContainer.setBackground(Color.BLACK);
        dialogueContainer.setBorder(BorderFactory.createEmptyBorder(0, 25, 0, 25));
        dialogueContainer.add(scrollPane, BorderLayout.CENTER);
        bottomPanel.add(dialogueContainer, BorderLayout.CENTER);

        choiceButtonPanel = new JPanel(new GridLayout(4, 1, 5, 5));
        choiceButtonPanel.setBackground(Color.BLACK);
        choiceButtonPanel.setBorder(BorderFactory.createEmptyBorder(5, 35, 15, 35));

        choice1 = new JButton();
        choice2 = new JButton();
        choice3 = new JButton();
        choice4 = new JButton();
        JButton[] choices = {choice1, choice2, choice3, choice4};

        for (int i = 0; i < choices.length; i++) {
            styleButton(choices[i]);
            choices[i].setActionCommand("c" + (i + 1));
            choices[i].addActionListener(choiceHandler);
            choiceButtonPanel.add(choices[i]);
        }
        bottomPanel.add(choiceButtonPanel, BorderLayout.SOUTH);

        con.add(bottomPanel, BorderLayout.SOUTH);
        con.revalidate();
        con.repaint();
    }

    //button style
    public void styleButton(JButton button) {
        button.setForeground(Color.WHITE);
        button.setBackground(Color.BLACK);
        button.setFont(normalFont);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setOpaque(false);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    //images
    class ImagePanel extends JPanel {
        BufferedImage image;

        ImagePanel() {
            setBackground(Color.BLACK);
        }

        void setImage(BufferedImage img) {
            this.image = img;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (image == null) return;

            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            double scale = Math.min(
                    (double) getWidth() / image.getWidth(),
                    (double) getHeight() / image.getHeight()
            );
            int w = (int) (image.getWidth() * scale);
            int h = (int) (image.getHeight() * scale);
            int x = (getWidth() - w) / 2;
            int y = (getHeight() - h) / 2;
            g2.drawImage(image, x, y, w, h, null);
        }
    }

    public BufferedImage loadImage(String path) {
        if (path == null || path.isEmpty()) return null;
        if (imageCache.containsKey(path)) return imageCache.get(path);

        BufferedImage img = null;
        try {
            java.net.URL url = getClass().getResource(path);
            if (url != null) {
                img = ImageIO.read(url);
            } else {
                System.err.println("Image not found: " + path);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        imageCache.put(path, img);
        return img;
    }

    //typewriter effect
    private void startTyping(String text) {
        stopTyping();
        fullText = text;
        charIndex = 0;
        mainTextArea.setText("");
        hideChoices(); // choices appear once the text has finished

        typeTimer = new javax.swing.Timer(TYPE_DELAY, e -> typeNextChar());
        typeTimer.setInitialDelay(TYPE_DELAY);
        typeTimer.start();
    }

    private void typeNextChar() {
        if (charIndex >= fullText.length()) {
            finishTyping();
            return;
        }

        char ch = fullText.charAt(charIndex++);
        mainTextArea.append(String.valueOf(ch));
        mainTextArea.setCaretPosition(mainTextArea.getDocument().getLength());

        if (charIndex >= fullText.length()) {
            finishTyping();
            return;
        }

        // small pauses after punctuation so it reads naturally
        char next = fullText.charAt(charIndex);
        int delay = TYPE_DELAY;
        if ((ch == '.' || ch == '!' || ch == '?') && (next == ' ' || next == '\n' || next == '"')) {
            delay = TYPE_DELAY_STOP;
        } else if (ch == ',' || ch == ';' || ch == ':') {
            delay = TYPE_DELAY_COMMA;
        }
        typeTimer.setDelay(delay);
    }

    private void finishTyping() {
        stopTyping();
        mainTextArea.setText(fullText);
        mainTextArea.setCaretPosition(mainTextArea.getDocument().getLength());
        applyChoices();
    }

    private void skipTyping() {
        if (typeTimer != null) finishTyping();
    }

    private void stopTyping() {
        if (typeTimer != null) {
            typeTimer.stop();
            typeTimer = null;
        }
    }

    private void hideChoices() {
        JButton[] all = {choice1, choice2, choice3, choice4};
        for (JButton b : all) {
            b.setText("");
            b.setVisible(false);
        }
    }

    private void applyChoices() {
        setChoice(choice1, pendingChoices[0]);
        setChoice(choice2, pendingChoices[1]);
        setChoice(choice3, pendingChoices[2]);
        setChoice(choice4, pendingChoices[3]);
    }

    //save/load. 3 slots
    public boolean saveGame(int slot) {
        if (slot < 0 || slot >= MAX_SLOTS) return false;

        Properties p = new Properties();
        p.setProperty("position", position);
        p.setProperty("heat", String.valueOf(heat));
        p.setProperty("actions", String.valueOf(actions));
        p.setProperty("hasEvidence", String.valueOf(hasEvidence));
        p.setProperty("allyMade", String.valueOf(allyMade));
        p.setProperty("didCommunity", String.valueOf(didCommunity));
        p.setProperty("didMara", String.valueOf(didMara));
        p.setProperty("didBreakIn", String.valueOf(didBreakIn));

        try (FileOutputStream out = new FileOutputStream(SAVE_FILES[slot])) {
            p.store(out, "Stories of the Shore save slot " + (slot + 1));
            return true;
        } catch (IOException e) {
            JOptionPane.showMessageDialog(window, "Could not save: " + e.getMessage());
            return false;
        }
    }

    public boolean loadGame(int slot) {
        if (slot < 0 || slot >= MAX_SLOTS) return false;

        Properties p = readSlot(slot);
        if (p == null) {
            JOptionPane.showMessageDialog(window, "Could not load Slot " + (slot + 1) + ".");
            return false;
        }

        try {
            position = p.getProperty("position", "start");
            heat = Integer.parseInt(p.getProperty("heat", "0"));
            actions = Integer.parseInt(p.getProperty("actions", "0"));
            hasEvidence = Boolean.parseBoolean(p.getProperty("hasEvidence", "false"));
            allyMade = Boolean.parseBoolean(p.getProperty("allyMade", "false"));
            didCommunity = Boolean.parseBoolean(p.getProperty("didCommunity", "false"));
            didMara = Boolean.parseBoolean(p.getProperty("didMara", "false"));
            didBreakIn = Boolean.parseBoolean(p.getProperty("didBreakIn", "false"));
            lastNote = "";
            return true;
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(window, "Slot " + (slot + 1) + " is corrupted.");
            return false;
        }
    }

    //null if empty or unreadble slot
    private Properties readSlot(int slot) {
        if (!SAVE_FILES[slot].exists()) return null;

        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream(SAVE_FILES[slot])) {
            p.load(in);
            return p;
        } catch (IOException e) {
            return null;
        }
    }

    //true if one out of 3 slots has a save
    private boolean anySaveExists() {
        for (File f : SAVE_FILES) {
            if (f.exists()) return true;
        }
        return false;
    }

    private String slotSummary(int slot) {
        Properties p = readSlot(slot);
        if (p == null) return "Empty";

        try {
            int day = Integer.parseInt(p.getProperty("actions", "0")) + 1;
            String ev = p.getProperty("hasEvidence", "false").equals("true") ? "Yes" : "No";
            return "Day " + day + "  |  Evidence: " + ev + "  |  " + p.getProperty("position", "start");
        } catch (NumberFormatException e) {
            return "Corrupted";
        }
    }

    private int pickSlot(boolean saving) {
        while (true) {
            Object[] options = new Object[MAX_SLOTS + 1];
            for (int i = 0; i < MAX_SLOTS; i++) {
                options[i] = "Slot " + (i + 1) + ": " + slotSummary(i);
            }
            options[MAX_SLOTS] = "Cancel";

            int pick = JOptionPane.showOptionDialog(
                    window,
                    saving ? "Choose a slot to save to:" : "Choose a slot to load:",
                    saving ? "Save Game" : "Load Game",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.PLAIN_MESSAGE,
                    null,
                    options,
                    options[0]
            );

            if (pick < 0 || pick == MAX_SLOTS) return -1; // closed or Cancel

            boolean empty = !SAVE_FILES[pick].exists();

            if (saving && !empty) {
                int ok = JOptionPane.showConfirmDialog(
                        window,
                        "Overwrite Slot " + (pick + 1) + "?",
                        "Overwrite",
                        JOptionPane.YES_NO_OPTION
                );
                if (ok != JOptionPane.YES_OPTION) continue; // back to the picker
            }

            if (!saving && empty) {
                JOptionPane.showMessageDialog(window, "That slot is empty.");
                continue; // back to the picker
            }

            return pick;
        }
    }

    public void resetState() {
        position = "start";
        heat = 0;
        actions = 0;
        hasEvidence = false;
        allyMade = false;
        didCommunity = false;
        didMara = false;
        didBreakIn = false;
        lastNote = "";
    }

    //Jump to whichever scene matches a saved position string
    public void goToScene(String pos) {
        switch (pos) {
            case "beach":         beach(); break;
            case "coral":         coral(); break;
            case "fishing":       fishing(); break;
            case "smell":         smell(); break;
            case "discovery":     discovery(); break;
            case "gate":          gate(); break;
            case "authorities":   authorities(); break;
            case "refused":       refused(); break;
            case "article":       article(); break;
            case "hub":           hub(); break;
            case "community":     community(); break;
            case "mara":          mara(); break;
            case "breakIn":       breakIn(); break;
            case "breakInSmash":  breakInSmash(); break;
            case "breakInPhoto":  breakInPhoto(); break;
            case "climax":        climax(); break;
            case "wavers":        wavers(); break;
            case "endGood":       endGood(); break;
            case "endBadSabotage":endBadSabotage(); break;
            case "endBadCaught":  endBadCaught(); break;
            default:              sceneStart(); break;
        }
    }

    //display a scene
    public void showScene(
            String imagePath,
            String speaker,
            String dialogue,
            String a, String b, String c, String d
    ) {
        imagePanel.setImage(loadImage(imagePath));
        nameLabel.setText(speaker);

        statusLabel.setText("Day " + (actions + 1)
                + "   |   Evidence: " + (hasEvidence ? "Yes" : "No"));

        // choices are stored and revealed when the typewriter finishes
        pendingChoices[0] = a;
        pendingChoices[1] = b;
        pendingChoices[2] = c;
        pendingChoices[3] = d;

        startTyping(dialogue);
    }

    private void setChoice(JButton button, String text) {
        boolean has = text != null && !text.isEmpty();
        button.setText(has ? text : "");
        button.setVisible(has);
    }

    //story: Act 1
    public void sceneStart() {
        position = "start";
        showScene(
                "/images/start.jpg",
                "Narrator",
                "Elias Navarro spent forty long years chasing headlines through smoke-filled newsrooms and rain-soaked courthouse steps, and now the only thing he chases is the slow, patient rhythm of the tide. "
                        + "Retirement by the sea was supposed to be pure bliss, with lazy mornings, a well-worn fishing rod, and the bright coral reef shimmering just offshore. "
                        + "But ever since the abandoned factory down the coast was sold to some faceless, big-money company, a nagging feeling has settled in his gut and refused to leave, "
                        + "and this morning, with the sea breeze tugging at his collar, Elias decides to spend his time on:",
                "•  Cleaning the litter off the beach",
                "•  Checking on the coral",
                "•  Go fishing",
                "•  Follow the strange smell down the shore"
        );
    }

    public void beach() {
        position = "beach";
        showScene(
                "/images/beach.jpg",
                "Elias",
                "\"Yeesh!\" Bottles, packaging, and tangled fishing nets lie scattered across the sand, and it seems the tide keeps delivering far more than it ever carries away. "
                        + "By noon, with his back aching and his gloves soaked through, Elias has filled six heavy sacks, and he straightens up with a scowl, muttering, \"Surely all of this can't be from tourists?\"\n\n"
                        + "Then he turns over a cracked barrel lid stamped with a faded chemical warning, and a sudden prickle runs across his skin as if the beach itself were warning him away. "
                        + "\"Something has leaked from upstream,\" he whispers, and the old reporter's instincts begin to stir.\n",
                "•  Continue",
                "", "", ""
        );
    }

    public void coral() {
        position = "coral";
        showScene(
                "/images/placeholder.jpg",
                "Elias",
                "He slips into the cool water with his old snorkel and drifts toward the reef he has loved for years, but his heart sinks the moment the coral comes into view. "
                        + "Where there were once vivid colors and darting schools of fish, there is now only a bleached, ghostly white, and the water is eerily still, as though the sea itself were holding its breath.\n\n"
                        + "He lifts his head above the surface and looks back toward the shore, his eyes settling on the dark outline of the factory. "
                        + "\"Bleaching doesn't happen overnight in water this cold,\" he mutters. \"Someone is poisoning this place.\"",
                "•  Continue",
                "", "", ""
        );
    }

    public void fishing() {
        position = "fishing";
        showScene(
                "/images/placeholder.jpg",
                "Elias",
                "He settles into his lucky chair, fishing pole in hand, tucked perfectly beneath the shade of his umbrella at just the right distance from the water for a long and leisurely afternoon. "
                        + "Then comes a sudden tug, and he hauls up a fish with open sores along its belly, the water dripping from its scales smelling strongly of oil.\n\n"
                        + "Elias stares at it for a long moment before carefully wrapping it in newspaper, because old habits die hard and a reporter always keeps his proof.\n\n"
                        + "(You now have EVIDENCE.)",
                "•  Continue",
                "", "", ""
        );
    }

    public void smell() {
        position = "smell";
        showScene(
                "/images/placeholder.jpg",
                "Narrator",
                "The wind carries a sharp, sour stink that smells like old pennies and bleach, creeping into the air and spoiling what should have been a peaceful morning. "
                        + "Elias follows it along the shoreline, step after careful step, until the golden sand fades into a dull gray and the waves begin to foam against his boots.\n\n"
                        + "Just ahead, half hidden by tangled seaweed, a rusted pipe juts out from a crumbling concrete wall.",
                "•  Continue",
                "", "", ""
        );
    }

    public void discovery() {
        position = "discovery";
        showScene(
                "/images/placeholder.jpg",
                "Narrator",
                "As dusk settles over the bay, a thick brown stream pours from the factory pipe and spreads slowly into the water, staining the shallows like ink spilled across a map. "
                        + "Nobody is watching, and, Elias realizes with a bitter twist in his stomach, nobody ever is.\n\n"
                        + "He crouches low behind a weathered rock, his heart pounding, and feels the journalist inside him finally wake up after all these quiet years.",
                "•  Photograph the dumping",
                "•  Collect a water sample",
                "•  March to the gate and confront the workers",
                ""
        );
    }

    public void gate() {
        position = "gate";
        showScene(
                "/images/placeholder.jpg",
                "Security Guard",
                "\"Private property, old man. Whatever you think you saw out there, you didn't see it. Now get lost, or I call the police.\"\n\n"
                        + "The guard stares at Elias for a long, cold moment, memorising every line of his face, and Elias walks away realizing he has learned absolutely nothing while the factory has learned exactly who he is.   (+1 Heat)",
                "•  Walk away and see the authorities",
                "", "", ""
        );
    }

    public void authorities() {
        position = "authorities";
        showScene(
                "/images/placeholder.jpg",
                "Narrator",
                "The next morning Elias stands inside the municipal hall, where the air smells of floor polish and old paperwork. "
                        + "The factory has only been there for a few months, yet its permits already hang neatly framed on the wall, as though they had been waiting there for years.\n\n"
                        + "Elias takes a slow breath and wonders how he should handle this.",
                "•  Plead his case to Officer Tomas",
                "•  Skip the officials and write an exposé",
                "•  Forget them. He'll handle it himself",
                ""
        );
    }

    public void refused() {
        position = "refused";
        showScene(
                "/images/placeholder.jpg",
                "Officer Tomas",
                "\"Sir, the factory's permits are completely valid. If you'd like to file a formal complaint, we'll be happy to review it in six to eight months.\" "
                        + "He is already reaching for his phone before Elias has even finished explaining.\n\n"
                        + "The man who spent forty years exposing corrupt mayors and crooked contractors knows a brush-off when he hears one, and the anger rising in his chest feels very much like old times.",
                "•  Fine. Write the exposé",
                "•  Take matters into his own hands",
                "",
                ""
        );
    }

    public void article() {
        position = "article";
        showScene(
                "/images/placeholder.jpg",
                "Narrator",
                "Elias's old editor agrees to run the piece, but it lands on page eleven, buried between the weather forecast and a recipe for fish stew, and few people read it. "
                        + "One reader does, however, and that night a folded note slides quietly under Elias's door:\n\n"
                        + "\"I work inside the plant. I know what they're dumping. Meet me at the diner. - M.\"   (Ally unlocked)",
                "•  Continue",
                "", "", ""
        );
    }

    //Act 2
    public void hub() {
        position = "hub";

        String c1 = didCommunity ? "" : "•  Rally the villagers for a beach cleanup";
        String c2 = (allyMade && !didMara) ? "•  Meet the mystery tipster at the diner" : "";
        String c3 = didBreakIn ? "" : "•  Sneak into the factory after dark";
        String c4 = actions >= 2 ? "•  Go to the factory gate. Time for a showdown" : "";

        String note = lastNote.isEmpty() ? "" : lastNote + "\n\n";
        lastNote = "";

        showScene(
                "/images/placeholder.jpg",
                "Elias",
                note + "Back at the cottage, Elias spreads his notes, photographs, and half-finished sketches across the kitchen table while the evening light fades through the window. "
                        + "The shareholders' meeting is only three days away, and he knows the factory will never be more exposed than when its owners are standing in front of the cameras.\n\n"
                        + "What does he do with today?",
                c1, c2, c3, c4
        );
    }

    public void community() {
        position = "community";
        showScene(
                "/images/placeholder.jpg",
                "Narrator",
                "Word spreads through the village faster than any newspaper ever could, and by Saturday morning forty villagers have shown up with gloves and sacks, "
                        + "kids dragging old nets across the sand while grandmothers sit in circles sorting plastic from glass.\n\n"
                        + "Together they clear a full kilometre of coastline, and as they work, they begin to learn who is truly responsible for the mess, until a line of angry neighbors is ready to sign a petition.   (Community support gained)",
                "•  Continue",
                "", "", ""
        );
    }

    public void mara() {
        position = "mara";
        showScene(
                "/images/placeholder.jpg",
                "Mara Lim",
                "She is a young process engineer sitting in the corner booth, her hands trembling around a cup of coffee that has long since gone cold. "
                        + "\"They run the pumps at night and falsify the waste logs,\" she says in a low voice, glancing at the door. \"I have copies. I just... I need this job.\"\n\n"
                        + "A thick envelope rests on the table between you, and the choice of what to do with it feels heavier than the paper inside.",
                "•  Ask her to go public with her name",
                "•  Take only the documents and protect her",
                "", ""
        );
    }

    public void breakIn() {
        position = "breakIn";
        showScene(
                "/images/placeholder.jpg",
                "Narrator",
                "At midnight, with only the moon and the hum of distant machinery for company, Elias slips through a gap in the fence and pushes open a propped door, and suddenly he is standing inside the pump room. "
                        + "The air vibrates with the low drone of engines, a control panel glows faintly in the dark, and in the corner sits a filing cabinet marked 'DISCHARGE LOGS'.\n\n"
                        + "He has maybe ten minutes before the next patrol comes through.",
                "•  Smash the main discharge pump",
                "•  Photograph the logs and leave",
                "•  Lose his nerve and go home",
                ""
        );
    }

    public void breakInSmash() {
        position = "breakInSmash";
        showScene(
                "/images/placeholder.jpg",
                "Narrator",
                "He swings the crowbar once, twice, three times, and with a final groaning cough the great pump shudders and dies, so that for one night at least the bay will run clear. "
                        + "Then the alarm begins to wail, floodlights snap on across the yard, and a camera blinks red over Elias's shoulder as he scrambles through the fence and barely escapes into the dark.   (+2 Heat)",
                "•  Slip home before dawn",
                "", "", ""
        );
    }

    public void breakInPhoto() {
        position = "breakInPhoto";
        showScene(
                "/images/breakin.png",
                "Narrator",
                "Click, click, click. Page after page passes beneath his camera, full of dumping volumes, dates, and signatures, every line of it contradicting the factory's glossy public reports. "
                        + "He slips back out the way he came, quiet as a shadow, or almost, because just as he reaches the fence a guard's flashlight sweeps across the wall behind him.   (+1 Heat, EVIDENCE)",
                "•  Slip home before dawn",
                "", "", ""
        );
    }

    //Act 3
    public void climax() {
        position = "climax";
        showScene(
                "/images/placeholder.jpg",
                "Director Aldana",
                "The factory gates swing open with a heavy groan, and Director Aldana steps out in a pressed grey suit, flanked by a wall of security guards. "
                        + "Behind Elias the villagers gather in a restless crowd, phones raised and cameras ready, and the whole shoreline seems to hold its breath.\n\n"
                        + "\"Mr. Navarro. I'm told you've been very busy lately. Please, say what you came here to say.\"",
                "•  Lay out the evidence, the logs, and the petition",
                "•  Stop talking. Sabotage the pump",
                "•  Not yet. Go back and gather more support",
                ""
        );
    }

    public void wavers() {
        position = "wavers";
        showScene(
                "/images/placeholder.jpg",
                "Director Aldana",
                "With the cameras rolling, Aldana studies the logs in his hands, the angry faces of the villagers, and finally the young engineer standing quietly in the crowd, and slowly his confident jaw begins to tighten. "
                        + "\"If this goes to print, the company is finished,\" he says at last, his voice much lower than before. \"So tell me, journalist. What do you want?\"",
                "•  \"Stop dumping, and sell clean water instead.\"",
                "•  \"Shut it all down. Today.\"",
                "", ""
        );
    }

    //endings
    public void endGood() {
        position = "endGood";
        showScene(
                "/images/placeholder.jpg",
                "GOOD ENDING: Clean Water",
                "Aldana's board is terrified of the headlines, and Elias hands them a way out that none of them expected: convert the plant to water filtration, and let the very pipe that once poisoned the bay become the one that cleans it. "
                        + "Mara leads the redesign with a steady hand and a proud smile.\n\n"
                        + "A year later the bay is a brilliant blue, the coral is blooming in a hundred bright colors, and Elias is back in his lucky chair beneath his umbrella, fishing in peace, with a pipe at his back that now cleans the sea.\n\n"
                        + "Thank you for playing Stories of the Shore!",
                "•  Play Again?",
                "•  Main Menu",
                "", ""
        );
    }

    public void endBadSabotage() {
        position = "endBadSabotage";
        showScene(
                "/images/placeholder.jpg",
                "BAD ENDING: Behind Bars",
                "Words fail him, or perhaps his patience simply runs out, and Elias goes in after dark to smash what he could never argue away.\n\n"
                        + "By morning the police are pounding on his door, with charges of vandalism and breaking and entering already waiting, and within a week the pump is replaced as if nothing had happened. "
                        + "The pipe keeps running, the coral keeps dying, and Elias's dream of a seaside retirement becomes a cell with no view at all.",
                "•  Play Again?",
                "•  Main Menu",
                "", ""
        );
    }

    public void endBadCaught() {
        position = "endBadCaught";
        showScene(
                "/images/placeholder.jpg",
                "BAD ENDING: Caught on Camera",
                "Aldana smiles, slow and sharp. \"Funny, Mr. Navarro, but I seem to have footage of you in my pump room the other night.\"\n\n"
                        + "The crowd falls silent, and every phone that had been raised in his defense slowly lowers. Elias's evidence is tainted, his credibility is gone in a single breath, "
                        + "and the police arrive before he can even finish his sentence, while behind the gates the factory goes on dumping as if nothing had ever happened.",
                "•  Play Again?",
                "•  Main menu",
                "", ""
        );
    }

    //helpers
    private boolean strongCase() {
        return hasEvidence && didCommunity && didMara;
    }

    private void backToHub() {
        actions++;
        hub();
    }

    //handlers
    public class ChoiceHandler implements ActionListener {
        public void actionPerformed(ActionEvent event) {
            String choice = event.getActionCommand();

            switch (position) {
                case "start":
                    if (choice.equals("c1")) beach();
                    if (choice.equals("c2")) coral();
                    if (choice.equals("c3")) { hasEvidence = true; fishing(); }
                    if (choice.equals("c4")) { smell(); }
                    break;

                case "beach":
                case "coral":
                case "fishing":
                case "smell":
                    if (choice.equals("c1")) discovery();
                    break;

                case "discovery":
                    if (choice.equals("c1")) { hasEvidence = true; authorities(); }
                    if (choice.equals("c2")) { hasEvidence = true; authorities(); }
                    if (choice.equals("c3")) { heat++; gate(); }
                    break;

                case "gate":
                    if (choice.equals("c1")) authorities();
                    break;

                case "authorities":
                    if (choice.equals("c1")) refused();
                    if (choice.equals("c2")) { allyMade = true; article(); }
                    if (choice.equals("c3")) hub();
                    break;

                case "refused":
                    if (choice.equals("c1")) { allyMade = true; article(); }
                    if (choice.equals("c2")) hub();
                    break;

                case "article":
                    if (choice.equals("c1")) hub();
                    break;

                case "hub":
                    if (choice.equals("c1") && !didCommunity) {
                        didCommunity = true;
                        community();
                    }
                    if (choice.equals("c2") && allyMade && !didMara) {
                        mara();
                    }
                    if (choice.equals("c3") && !didBreakIn) {
                        breakIn();
                    }
                    if (choice.equals("c4") && actions >= 2) {
                        climax();
                    }
                    break;

                case "community":
                    if (choice.equals("c1")) backToHub();
                    break;

                case "mara":
                    if (choice.equals("c1")) {
                        didMara = true;
                        hasEvidence = true;
                        lastNote = "Mara agrees to speak. Her courage is contagious.";
                        backToHub();
                    }
                    if (choice.equals("c2")) {
                        didMara = true;
                        hasEvidence = true;
                        lastNote = "Mara slips away, relieved. The documents are safe.";
                        backToHub();
                    }
                    break;

                case "breakIn":
                    if (choice.equals("c1")) {
                        didBreakIn = true;
                        heat += 2;
                        breakInSmash();
                    }
                    if (choice.equals("c2")) {
                        didBreakIn = true;
                        heat++;
                        hasEvidence = true;
                        breakInPhoto();
                    }
                    if (choice.equals("c3")) {
                        lastNote = "Elias turns back at the fence. Maybe that's wiser.";
                        hub();
                    }
                    break;

                case "breakInSmash":
                case "breakInPhoto":
                    if (choice.equals("c1")) backToHub();
                    break;

                case "climax":
                    if (choice.equals("c1")) {
                        if (heat >= 3)          endBadCaught();
                        else if (strongCase())  wavers();
                        else                    endBadSabotage();
                    }
                    if (choice.equals("c2")) endBadSabotage();
                    if (choice.equals("c3")) {
                        lastNote = "Elias retreats. There's still time to build his case.";
                        hub();
                    }
                    break;

                case "wavers":
                    if (choice.equals("c1")) endGood();
                    if (choice.equals("c2")) endBadSabotage();
                    break;

                case "endGood":
                case "endBadSabotage":
                case "endBadCaught":
                    if (choice.equals("c1")) { resetState(); sceneStart(); }
                    if (choice.equals("c2")) createTitleScreen();
                    break;
            }
        }
    }

    public class TitleScreenHandler implements ActionListener {
        public void actionPerformed(ActionEvent event) {
            switch (event.getActionCommand()) {
                case "start":
                    resetState();
                    createGameScreen();
                    sceneStart();
                    break;

                case "continue": {
                    int slot = pickSlot(false);
                    if (slot >= 0 && loadGame(slot)) {
                        createGameScreen();
                        goToScene(position);
                    }
                    break;
                }

                case "quit":
                    System.exit(0);
                    break;
            }
        }
    }
}