/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package gui;

import java.awt.*;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.*;
import javax.swing.border.Border;

import static java.lang.System.out;

/**
 * @author jaraics <jaraics+code at google.com>
 */


public class kijelzoGUI {

    private JLabel number;
    private JLabel book;
    private JLabel time;
    private FadingPanel panel;
    private JPanel timepanel;
    // The clock sits in a full-screen box; two spacers place it at a random spot that changes every
    // few minutes, so its digits never stay on the same pixels (no burn-in on the display).
    private Box clockBox;
    private Box.Filler clockLeft;
    private Box.Filler clockTop;
    private Box.Filler clockBottom;
    private final java.util.Random random = new java.util.Random();
    private int componentWidth;
    private int componentHeight;
    private String oldstring;
    private Font font;
    private JFrame f;
    private volatile boolean contentVisible = false;

    public static final String SCREEN_ID = "content.screen";
    public static final String WS_PROPERTY_FILE = "server.properties";
    public static final String SHOWTIME = "content.time";
    // Text colours of line 1 (book) and line 2 (number) as RRGGBB; orange is the original colour
    public static final String COLOR1 = "content.color1";
    public static final String COLOR2 = "content.color2";
    private static final String DEFAULT_COLOR = "FFC800";
    // The clock is dark gray by default: discreet, yet readable on the black screen
    private static final String DEFAULT_CLOCK_COLOR = "505050";
    // Clock colour as RRGGBB (dark gray by default) and how often the clock moves (minutes, 0 = never)
    public static final String CLOCK_COLOR = "content.time.color";
    public static final String CLOCK_MOVE_MINUTES = "content.time.move.minutes";
    private static final int DEFAULT_CLOCK_MOVE_MINUTES = 5;
    // A full fade of the panel takes ~2.5 s (FadingPanel: 0.03 per 75 ms); wait a bit longer
    private static final int CLOCK_FADE_MS = 2800;
    public static final String HIDE_MINUTES = "content.hide.minutes";
    private static final int DEFAULT_HIDE_MINUTES = 30;
    private static final int MAX_HIDE_MINUTES = 24 * 60;

    public static Properties properties;

    static {
        try {
            properties = new Properties();
            properties.load(new FileInputStream(WS_PROPERTY_FILE));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public kijelzoGUI() {
        GraphicsConfiguration gc = null;
        GraphicsDevice displayDevice;
        GraphicsConfiguration[] gcss = new GraphicsConfiguration[100];
        {
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            GraphicsDevice[] gs = ge.getScreenDevices();

//            int k=0;
//
//            for (int j = 0; j < gs.length; j++) {
//                GraphicsDevice gd = gs[j];
//                GraphicsConfiguration[] gcs =
//                        gd.getConfigurations();
//
//                for (int i = 0; i < gcs.length; i++) {
//                    System.out.println(gcs[i].getBounds().toString());
//                    gcss[k++] = gcs[i];
//                    gc = gcs[i];
//                    }
//                }
            displayDevice = gs[Integer.parseInt(properties.getProperty(SCREEN_ID))];
            gc = displayDevice.getDefaultConfiguration();
        }


        f = new JFrame(gc);
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        f.setUndecorated(true);  //no window bars and buttons
        f.setBackground(Color.BLACK);

        Rectangle gcBounds = gc.getBounds();


        f.setBounds(gcBounds);
        // int xoffs = gcBounds.x;
        // int yoffs = gcBounds.y;

        f.setLocation(gcBounds.getLocation().x, gcBounds.getLocation().y);


        number = new JLabel("");
        book = new JLabel("");
        time = new JLabel("10:20");

        /*time.setHorizontalAlignment(SwingConstants.RIGHT);
        time.setHorizontalTextPosition(SwingConstants.RIGHT);
        time.setVerticalAlignment(SwingConstants.BOTTOM);
        time.setVerticalTextPosition(SwingConstants.BOTTOM);*/

        number.setAlignmentX(Component.CENTER_ALIGNMENT);
        book.setAlignmentX(Component.CENTER_ALIGNMENT);

        Border border = BorderFactory.createEmptyBorder(0, 0, 0, 0);
        number.setBorder(null);
        book.setBorder(border);

        panel = new FadingPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.BLACK);
        // Glue above and below centres the text vertically instead of starting at the top edge
        panel.add(Box.createVerticalGlue());
        panel.add(book);
        panel.add(number);
        panel.add(createClockBox());
        panel.add(Box.createVerticalGlue());

        //panel.set
        //timepanel = new JPanel(  new FlowLayout(FlowLayout.RIGHT));
        //timepanel.add(time);


        //JPanel jpnl = new JPanel();
        //jpnl.show();

        f.getContentPane().add(panel);
        //f.add(timepanel);
        //Font font = number.getFont().deriveFont(220f); //getFont must be called after a fnt has been set, or the Component has a parent
        //timepanel.setAlignmentX(f.getWidth()-200);
        //timepanel.setAlignmentY(f.getHeight()-50);
        //timepanel.setVisible(false);

        //Font font = number.getFont();
        font = new Font("Serif", Font.PLAIN, 220);
        componentWidth = f.getWidth() - 50;
        // Two lines share the height, keeping a margin of ~4% of the screen above and below
        int verticalMargin = f.getHeight() / 25;
        componentHeight = (f.getHeight() - 2 * verticalMargin) / 2;
        oldstring = new String("");

        out.println("f's width: " + f.getWidth());

        number.setForeground(color(COLOR2));
        number.setFont(font);

        book.setForeground(color(COLOR1));
        book.setFont(font);

        Font timefont = new Font("Serif", Font.PLAIN, 200);
        time.setForeground(color(CLOCK_COLOR));
        time.setFont(timefont);
        clockBox.setVisible(false);


        f.setCursor(Toolkit.getDefaultToolkit().createCustomCursor(
                new java.awt.image.BufferedImage(16, 16, java.awt.image.BufferedImage.TYPE_INT_ARGB),
                new Point(0, 0), "hidden"));

        f.setVisible(true);

        // On Linux desktops a screen-sized window stays below the taskbar; real fullscreen covers it.
        // Not on Windows: exclusive fullscreen there minimizes the window whenever it loses focus.
        if (!System.getProperty("os.name", "").startsWith("Windows") && displayDevice.isFullScreenSupported()) {
            displayDevice.setFullScreenWindow(f);
        }

        TimeThread tt = new TimeThread();
        tt.start();

        int moveMinutes = clockMoveMinutes();
        if (moveMinutes > 0) {
            javax.swing.Timer mover = new javax.swing.Timer(moveMinutes * 60 * 1000, e -> relocateClock());
            mover.start();
        }

        if ("1".equals(properties.getProperty(SHOWTIME))) {
            javax.swing.Timer startupClock = new javax.swing.Timer(10000, e -> {
                ((javax.swing.Timer) e.getSource()).stop();
                if (!contentVisible) {
                    showClock();
                    panel.myShow(true);
                }
            });
            startupClock.setRepeats(false);
            startupClock.start();
        }

    }

    /** The clock area: a row (left spacer, time, glue) between a top and a bottom spacer. */
    private Box createClockBox() {
        Dimension none = new Dimension(0, 0);
        clockLeft = new Box.Filler(none, none, none);
        clockTop = new Box.Filler(none, none, none);
        clockBottom = new Box.Filler(none, none, none);
        Box row = Box.createHorizontalBox();
        row.add(clockLeft);
        row.add(time);
        row.add(Box.createHorizontalGlue());
        clockBox = Box.createVerticalBox();
        clockBox.add(clockTop);
        clockBox.add(row);
        clockBox.add(clockBottom);
        return clockBox;
    }

    /** Shows the clock at a new random spot. */
    private void showClock() {
        moveClock();
        clockBox.setVisible(true);
    }

    /**
     * Moves a clock that is on screen: fades it out, puts it at a new random spot and fades it in
     * there. Skipped when text is shown or the clock is hidden (it gets a new spot when it reappears).
     * If text arrives during the fade, the text's own fade-in takes over and the clock stays hidden.
     */
    private void relocateClock() {
        if (contentVisible || !clockBox.isVisible()) {
            return;
        }
        panel.myHide(true);
        javax.swing.Timer fadeIn = new javax.swing.Timer(CLOCK_FADE_MS, e -> {
            if (!contentVisible && clockBox.isVisible()) {
                moveClock();
                panel.myShow(true);
            }
        });
        fadeIn.setRepeats(false);
        fadeIn.start();
    }

    /** Puts the clock at a random spot on the screen, keeping a small margin from the edges. */
    private void moveClock() {
        if (clockMoveMinutes() == 0) {
            setClockSpacers(-1, -1);   // fixed in the middle, as before
            return;
        }
        Dimension size = time.getPreferredSize();
        int margin = Math.min(f.getWidth(), f.getHeight()) / 20;
        int freeX = Math.max(0, f.getWidth() - size.width - 2 * margin);
        int freeY = Math.max(0, f.getHeight() - size.height - 2 * margin);
        setClockSpacers(random.nextInt(freeX + 1), random.nextInt(freeY + 1));
    }

    /** x, y = offset inside the free area; -1, -1 = centred. */
    private void setClockSpacers(int x, int y) {
        Dimension size = time.getPreferredSize();
        int margin = Math.min(f.getWidth(), f.getHeight()) / 20;
        int freeX = Math.max(0, f.getWidth() - size.width - 2 * margin);
        int freeY = Math.max(0, f.getHeight() - size.height - 2 * margin);
        if (x < 0) x = freeX / 2;
        if (y < 0) y = freeY / 2;
        Dimension left = new Dimension(x, 0);
        Dimension top = new Dimension(0, y);
        Dimension bottom = new Dimension(0, freeY - y);
        clockLeft.changeShape(left, left, left);
        clockTop.changeShape(top, top, top);
        clockBottom.changeShape(bottom, bottom, bottom);
        clockBox.revalidate();
        panel.repaint();
    }

    private static int clockMoveMinutes() {
        try {
            int minutes = Integer.parseInt(properties.getProperty(CLOCK_MOVE_MINUTES, "").trim());
            if (minutes >= 0 && minutes <= 24 * 60) {
                return minutes;
            }
        } catch (NumberFormatException ignored) {
        }
        return DEFAULT_CLOCK_MOVE_MINUTES;
    }

    public void setTime(String time) {
        //timepanel.setVisible(true);
    }

    public void setNumber(String number) {
        //this.number.setText(number);
        SetTextAndWait(this.number, number);
        clockBox.setVisible(false);
    }

    public void setBook(String book) {
        clockBox.setVisible(false);
        SetTextAndWait(this.book, book);
    }

    public void show() {
        panel.myShow(false);
        // panel.setVisible(true);
    }

    public void show(boolean animate) {
        contentVisible = true;
        clockBox.setVisible(false);
        panel.myShow(animate);
    }

    public void hide() {
        //panel.myHide(false);
        panel.setVisible(false);
    }

    public void hide(final boolean animate) {
        contentVisible = false;
        panel.hideNow(); // volatile write + repaint — executes immediately on calling thread
        SwingUtilities.invokeLater(() -> {
            setNumber("");
            setBook("");
            if ("1".equals(properties.getProperty(SHOWTIME))) {
                javax.swing.Timer clockTimer = new javax.swing.Timer(10000, e -> {
                    ((javax.swing.Timer) e.getSource()).stop();
                    if (!contentVisible) {
                        showClock();
                        panel.myShow(true);
                    }
                });
                clockTimer.setRepeats(false);
                clockTimer.start();
            }
        });
    }

    /** Largest size <= start at which text fits componentWidth, so the label never shows "...". */
    private int shrinkToFit(JLabel label, String text, int start) {
        int size = Math.max(start, 10);
        while (size > 10 && label.getFontMetrics(new Font("Serif", Font.PLAIN, size)).stringWidth(text) > componentWidth) {
            size -= 4;
        }
        return size;
    }

    private void SetTextAndWait(JLabel label, String text) {
        label.setText("");

        if ((label == number) && (text.length() < 4)) {
            // Short number / digit: keep big fixed font
            label.setFont(new Font("Serif", Font.PLAIN, shrinkToFit(label, text, 350)));
            label.setText(text);
        } else if (text.length() > 15 && text.indexOf(" ") != -1) {
            // Long text: split into 2 rows at the space nearest the middle
            int mid = text.length() / 2;
            int splitPos = text.indexOf(" "); // fallback: first space
            int minDist = Math.abs(splitPos - mid);
            for (int i = splitPos + 1; i < text.length(); i++) {
                if (text.charAt(i) == ' ') {
                    int dist = Math.abs(i - mid);
                    if (dist < minDist) {
                        minDist = dist;
                        splitPos = i;
                    }
                }
            }
            String line1 = text.substring(0, splitPos);
            String line2 = text.substring(splitPos + 1);

            // Width: constrained by the longer of the two lines
            int stringWidth = Math.max(
                label.getFontMetrics(font).stringWidth(line1),
                label.getFontMetrics(font).stringWidth(line2)
            );
            int newFontSize = (int) (font.getSize() * ((double) componentWidth / stringWidth));

            // Height: 4 visual rows total (2 per label) must fit the screen
            int fontSizeToUse = Math.min(newFontSize, f.getHeight() / 5);

            label.setHorizontalAlignment(SwingConstants.CENTER);
            fontSizeToUse = Math.min(shrinkToFit(label, line1, fontSizeToUse), shrinkToFit(label, line2, fontSizeToUse));
            label.setFont(new Font("Serif", Font.PLAIN, fontSizeToUse));
            label.setText("<html><center>" + line1 + "<br>" + line2 + "</center></html>");
        } else {
            // Short text (≤ 15 chars) or long text without spaces: scale by width
            // Always recompute: a cached size (old "oldstring" check) kept the 220 fallback
            // after hide() and cut the text with "..." on narrow 4:3 / 5:4 monitors.
            int stringWidth = label.getFontMetrics(font).stringWidth(text);
            if (stringWidth > 0) {
                double widthRatio = (double) componentWidth / (double) stringWidth;
                int newFontSize = (int) (font.getSize() * widthRatio);
                int fontSizeToUse = Math.min(Math.min(newFontSize, componentHeight), 350);
                label.setFont(new Font("Serif", Font.PLAIN, shrinkToFit(label, text, fontSizeToUse)));
            } else {
                label.setFont(new Font("Serif", Font.PLAIN, 220));
            }
            label.setText(text);
        }

        out.println(label.getFont().getSize());

        /*try {
            //if (text != null && text.length() > 10)
                //Thread.sleep(50);
            //Thread.sleep(50); //wait for those two labels to set their text
        } catch (InterruptedException ex) {
            Logger.getLogger(kijelzoGUI.class.getName()).log(Level.SEVERE, null, ex);
        }*/
    }

    public int getClock() {
        try {
            properties.load(new FileInputStream(WS_PROPERTY_FILE));
        } catch (IOException e) {
            e.printStackTrace();
        }
        System.out.println(" Clock value: " + properties.getProperty(SHOWTIME));
        return properties.getProperty(SHOWTIME).equals("1") ? 1 : 0;
    }

    public void setClock(String value) {
        properties.setProperty(SHOWTIME, value);
        saveProperties();
        System.out.println("Clock value: " + properties.getProperty(SHOWTIME));
    }

    /** Current text colours as "RRGGBB,RRGGBB" (line 1, line 2). */
    public String getColors() {
        return colorValue(COLOR1) + "," + colorValue(COLOR2);
    }

    /** Sets and saves both text colours (RRGGBB, '#' optional); returns false if one is invalid. */
    public boolean setColors(String color1, String color2) {
        if (!isColor(color1) || !isColor(color2)) {
            return false;
        }
        properties.setProperty(COLOR1, color1.trim().replace("#", "").toUpperCase());
        properties.setProperty(COLOR2, color2.trim().replace("#", "").toUpperCase());
        saveProperties();
        SwingUtilities.invokeLater(() -> {
            book.setForeground(color(COLOR1));
            number.setForeground(color(COLOR2));
        });
        return true;
    }

    /** Clock colour as RRGGBB. */
    public String getClockColor() {
        return colorValue(CLOCK_COLOR);
    }

    /** Sets and saves the clock colour (RRGGBB, '#' optional); returns false if invalid. */
    public boolean setClockColor(String value) {
        if (!isColor(value)) {
            return false;
        }
        properties.setProperty(CLOCK_COLOR, value.trim().replace("#", "").toUpperCase());
        saveProperties();
        SwingUtilities.invokeLater(() -> time.setForeground(color(CLOCK_COLOR)));
        return true;
    }

    /** Minutes the text stays on screen after the last change; 0 = until hidden by hand. */
    public int getHideMinutes() {
        try {
            int minutes = Integer.parseInt(properties.getProperty(HIDE_MINUTES, "").trim());
            if (minutes >= 0 && minutes <= MAX_HIDE_MINUTES) {
                return minutes;
            }
        } catch (NumberFormatException ignored) {
        }
        return DEFAULT_HIDE_MINUTES;
    }

    /** Sets and saves the hide time (0..1440 minutes); returns false if out of range. */
    public boolean setHideMinutes(int minutes) {
        if (minutes < 0 || minutes > MAX_HIDE_MINUTES) {
            return false;
        }
        properties.setProperty(HIDE_MINUTES, String.valueOf(minutes));
        saveProperties();
        return true;
    }

    private static boolean isColor(String value) {
        return value != null && value.trim().matches("#?[0-9A-Fa-f]{6}");
    }

    private static String colorValue(String key) {
        String fallback = CLOCK_COLOR.equals(key) ? DEFAULT_CLOCK_COLOR : DEFAULT_COLOR;
        String value = properties.getProperty(key, fallback);
        return isColor(value) ? value.trim().replace("#", "").toUpperCase() : fallback;
    }

    private static Color color(String key) {
        return new Color(Integer.parseInt(colorValue(key), 16));
    }

    private static void saveProperties() {
        try {
            java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
            properties.store(buffer, null);
            utils.SafeFile.write(new java.io.File(WS_PROPERTY_FILE), buffer.toByteArray());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public class TimeThread extends Thread {

        public void run() {
            int i = 0;
            DateFormat dateFormat = new SimpleDateFormat("HH:mm");
            //Date date = new Date();
            while (true) {

                //if(i%1000 == 0) {
                time.setText(dateFormat.format(new Date()));
                //String timeString = date.getHours() + ":" + date.getMinutes();
                //}
                try {
                    TimeThread.sleep(1000);
                } catch (InterruptedException e) {
                    e.printStackTrace();  //To change body of catch statement use File | Settings | File Templates.
                }
            }
        }
    }

}

   
