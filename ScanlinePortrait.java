import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

public class ScanlinePortrait extends JPanel {
    private BufferedImage sourceImage;
    private double[][] brightnessGrid;
    private int cols = 135;
    private int rows = 85;
    private int tick = 0;

    // অন্ধকার থেকে উজ্জ্বল অংশের জন্য horizontal/line glyphs
    private final char[] glyphs = {' ', '·', '-', '─', '═', '━', '█'};

    public ScanlinePortrait(String imagePath) {
        setBackground(Color.BLACK);
        setFont(new Font("Monospaced", Font.BOLD, 10));

        try {
            sourceImage = ImageIO.read(new File(imagePath));
            buildBrightnessGrid();
        } catch (Exception e) {
            System.err.println("ছবি লোড করা যায়নি। ফোল্ডারে 'portrait.jpg' আছে কি না চেক করুন।");
            e.printStackTrace();
        }

        // প্রতি 40ms পর পর animation frame আপডেট হবে (~25 FPS)
        new Timer(40, e -> {
            tick++;
            repaint();
        }).start();
    }

    private void buildBrightnessGrid() {
        if (sourceImage == null) return;

        // ছবির অনুপাত (aspect ratio) ঠিক রাখতে rows স্বয়ংক্রিয়ভাবে হিসাব করা হচ্ছে
        double imgAspect = (double) sourceImage.getWidth() / sourceImage.getHeight();
        // Monospaced character-এর উচ্চতা প্রস্থের প্রায় দ্বিগুণ হয়, তাই 0.52 factor ব্যবহার করা হয়েছে
        this.rows = Math.max(30, (int) (cols / imgAspect * 0.52));
        this.brightnessGrid = new double[rows][cols];

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                // ছোট একটি 2x2 বা 3x3 এলাকা গড় করে নিলে মুখের feature আরও পরিষ্কার আসে
                int startX = (int) ((double) c / cols * sourceImage.getWidth());
                int endX = Math.max(startX + 1, (int) ((double) (c + 1) / cols * sourceImage.getWidth()));
                int startY = (int) ((double) r / rows * sourceImage.getHeight());
                int endY = Math.max(startY + 1, (int) ((double) (r + 1) / rows * sourceImage.getHeight()));

                double sumLum = 0.0;
                int count = 0;

                for (int y = startY; y < endY && y < sourceImage.getHeight(); y++) {
                    for (int x = startX; x < endX && x < sourceImage.getWidth(); x++) {
                        int rgb = sourceImage.getRGB(x, y);
                        int red = (rgb >> 16) & 0xff;
                        int green = (rgb >> 8) & 0xff;
                        int blue = rgb & 0xff;

                        // Rec. 709 / standard luminance + সামান্য contrast বাড়ানো
                        double lum = (0.2126 * red + 0.7152 * green + 0.0722 * blue) / 255.0;
                        sumLum += lum;
                        count++;
                    }
                }

                double avgLum = (count > 0) ? (sumLum / count) : 0.0;
                // Contrast একটু বাড়িয়ে মুখ ও চুলের ডিটেইল আরও স্পষ্ট করা
                avgLum = Math.pow(avgLum, 0.85);
                brightnessGrid[r][c] = Math.min(1.0, Math.max(0.0, avgLum));
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (brightnessGrid == null) return;

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        FontMetrics fm = g2.getFontMetrics();
        int charWidth = fm.charWidth('━');
        int lineHeight = fm.getHeight();

        // পুরো প্যানেলের মাঝখানে ছবি বসানোর হিসাব
        int totalWidth = cols * charWidth;
        int totalHeight = rows * lineHeight;
        int startX = Math.max(20, (getWidth() - totalWidth) / 2);
        int startY = Math.max(30, (getHeight() - totalHeight) / 2 + fm.getAscent());

        for (int r = 0; r < rows; r++) {
            // হালকা horizontal scanline wave ও subtle pulse
            double wave = Math.sin(r * 0.22 + tick * 0.14) * 3.5;
            double scanBeam = Math.exp(-Math.pow(((r % rows) - ((tick * 1.5) % rows)) / 3.0, 2));

            StringBuilder rowBuilder = new StringBuilder(cols);
            for (int c = 0; c < cols; c++) {
                double baseLum = brightnessGrid[r][c];
                // হালকা shimmer/pulse effect
                double shimmer = 0.06 * Math.sin(c * 0.35 + r * 0.2 + tick * 0.2);
                double effectiveLum = Math.min(1.0, Math.max(0.0, baseLum + shimmer + scanBeam * 0.12));

                int glyphIndex = (int) (effectiveLum * (glyphs.length - 1));
                rowBuilder.append(glyphs[glyphIndex]);
            }

            // উজ্জ্বলতা অনুযায়ী হালকা grey থেকে bright white রঙের variation
            int shade = 185 + (int) (scanBeam * 70);
            shade = Math.min(255, shade);
            g2.setColor(new Color(shade, shade, shade));

            int drawX = startX + (int) Math.round(wave);
            int drawY = startY + r * lineHeight;
            g2.drawString(rowBuilder.toString(), drawX, drawY);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Scanline Portrait Animation");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(1150, 820);
            frame.setLocationRelativeTo(null);
            frame.add(new ScanlinePortrait("portrait.jpg"));
            frame.setVisible(true);
        });
    }
}