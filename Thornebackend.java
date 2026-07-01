import com.github.kwhat.jnativehook.GlobalScreen;
import com.github.kwhat.jnativehook.NativeHookException;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import com.github.kwhat.jnativehook.keyboard.NativeKeyListener;
import com.github.kwhat.jnativehook.mouse.NativeMouseEvent;
import com.github.kwhat.jnativehook.mouse.NativeMouseListener;

import javax.swing.*;
import java.awt.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Thornebackend extends JWindow
        implements NativeKeyListener, NativeMouseListener {

    private ImageIcon imgIdle, imgKey1, imgKey2;
    private ImageIcon imgMouseGrab, imgMouseClick;
    private ImageIcon imgEncourage, imgPraise;

    private JLabel label;
    private boolean keyToggle = false;

   
    private Timer keyResetTimer;      
    private Timer mouseClickTimer;    
    private Timer idleTimer;          
    private Timer activeTimer;        
    private Timer praiseDisplayTimer; 

    private long lastActiveTime = System.currentTimeMillis();
    private int activeMinutes = 0;
    private boolean isShowingSpecial = false; 

    public Thornebackend() {
        loadImages();
        setupWindow();
        setupTimers();
        setupNativeHook();
    }

    private void loadImages() {
        imgIdle       = loadIcon("images/Thorne.png");
        imgKey1       = loadIcon("images/Thornekeybord1.png");
        imgKey2       = loadIcon("images/Thornekeybord2.png");
        imgMouseGrab  = loadIcon("images/Thornemouse1.png");
        imgMouseClick = loadIcon("images/Thornemouse2.png");
        imgEncourage  = loadIcon("images/Thornecandothatt.png");
        imgPraise     = loadIcon("images/ThorneChocolate.png");
    }

    private ImageIcon loadIcon(String path) {
    java.net.URL url = getClass().getClassLoader().getResource(path);
    Image img;
    if (url != null) img = new ImageIcon(url).getImage();
    else img = new ImageIcon(path).getImage();
    
    Image scaled = img.getScaledInstance(150, 150, Image.SCALE_SMOOTH);
    return new ImageIcon(scaled);
}

    private void setupWindow() {
        setAlwaysOnTop(true);
        setBackground(new Color(0, 0, 0, 0)); 

        label = new JLabel(imgIdle);
        label.setOpaque(false);
        add(label);
        pack();

        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        Rectangle safeArea = ge.getMaximumWindowBounds();

        int x = 0;
        int y = safeArea.height - 150;

        setLocation(x, y); 
        setVisible(true);
    }

    private void setupTimers() {
        keyResetTimer = new Timer(300, e -> showImage(imgIdle));
        keyResetTimer.setRepeats(false);

        mouseClickTimer = new Timer(100, e -> showImage(imgMouseClick));
        mouseClickTimer.setRepeats(false);

        idleTimer = new Timer(60_000, e -> checkIdle());
        idleTimer.start();

        activeTimer = new Timer(60_000, e -> checkActive());
        activeTimer.start();

        praiseDisplayTimer = new Timer(5000, e -> {
            isShowingSpecial = false;
            showImage(imgIdle);
        });
        praiseDisplayTimer.setRepeats(false);
    }

    private void checkIdle() {
        long idleMs = System.currentTimeMillis() - lastActiveTime;
        if (idleMs >= 30 * 60 * 1000L && !isShowingSpecial) {
            showSpecial(imgEncourage);
        }
    }

    private void checkActive() {
        long idleMs = System.currentTimeMillis() - lastActiveTime;
        if (idleMs < 60_000) { 
            activeMinutes++;
            if (activeMinutes >= 10) {
                activeMinutes = 0;
                showSpecial(imgPraise);
            }
        }
    }

    private void showSpecial(ImageIcon icon) {
        isShowingSpecial = true;
        showImage(icon);
        praiseDisplayTimer.restart();
    }

    private void showImage(ImageIcon icon) {
        SwingUtilities.invokeLater(() -> {
            label.setIcon(icon);
            pack();
        });
    }

    @Override
    public void nativeKeyPressed(NativeKeyEvent e) {
        if (isShowingSpecial) return;
        lastActiveTime = System.currentTimeMillis();
        keyToggle = !keyToggle;
        showImage(keyToggle ? imgKey1 : imgKey2);
        keyResetTimer.restart();
    }

    @Override public void nativeKeyReleased(NativeKeyEvent e) {}
    @Override public void nativeKeyTyped(NativeKeyEvent e) {}

    @Override
    public void nativeMousePressed(NativeMouseEvent e) {
        if (isShowingSpecial) return;
        lastActiveTime = System.currentTimeMillis();
        showImage(imgMouseGrab);
        mouseClickTimer.restart();
    }

    @Override public void nativeMouseReleased(NativeMouseEvent e) {}
    @Override public void nativeMouseClicked(NativeMouseEvent e) {}

    private void setupNativeHook() {

        Logger logger = Logger.getLogger(GlobalScreen.class.getPackage().getName());
        logger.setLevel(Level.OFF);
        logger.setUseParentHandlers(false);

        try {
            GlobalScreen.registerNativeHook();
        } catch (NativeHookException ex) {
            System.err.println("Can't native hook" + ex.getMessage());
            System.exit(1);
        }
        GlobalScreen.addNativeKeyListener(this);
        GlobalScreen.addNativeMouseListener(this);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try { GlobalScreen.unregisterNativeHook(); }
            catch (NativeHookException ignored) {}
        }));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Thornebackend::new);
    }
}