package com.example.coconut;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Space-themed click GUI. Clicks come from the game's real mouse events, so they always register. */
public class ClickGuiScreen extends Screen {
    private interface Action {
        void run(int button, double mouseX);
    }

    private record Hit(int x1, int y1, int x2, int y2, Action action) {
    }

    private static final Feature.Category[] CATS = Feature.Category.values();
    private static final int HEADER = 18;
    private static final int ROW = 16;
    private static final int SROW = 13;

    private final List<Hit> hits = new ArrayList<>();
    private final float[] scroll = new float[CATS.length];

    private EditBox search;
    private String query = "";
    private int profile = 1;
    private String status = "";
    private long statusUntil;
    private String hoverDesc = "";

    private Feature.Setting dragSetting;
    private int dragX, dragW;

    // starfield
    private static final int STARS = 170;
    private final float[] sx = new float[STARS];
    private final float[] sy = new float[STARS];
    private final float[] sd = new float[STARS];
    private final float[] sp = new float[STARS];
    private double shootStart = -100;
    private double shootNext = 3;
    private float shootX, shootY;
    private final Random rnd = new Random();

    public ClickGuiScreen() {
        super(Component.literal("Coconut Client"));
        Random r = new Random(1337);
        for (int i = 0; i < STARS; i++) {
            sx[i] = r.nextFloat();
            sy[i] = r.nextFloat();
            sd[i] = 0.2f + r.nextFloat() * 0.8f;
            sp[i] = r.nextFloat() * 6.28f;
        }
    }

    @Override
    protected void init() {
        search = new EditBox(this.font, this.width - 134, 5, 126, 14, Component.literal("Search"));
        search.setHint(Component.literal("Search modules..."));
        search.setValue(query);
        search.setResponder(s -> query = s.toLowerCase().trim());
        addRenderableWidget(search);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // we paint our own background (and skip the blur)
    }

    @Override
    public void removed() {
        Features.save();
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        int btn = event.button();
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (mx >= h.x1 && mx < h.x2 && my >= h.y1 && my < h.y2) {
                if (search != null) search.setFocused(false);
                h.action.run(btn, mx);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragSetting != null) {
            applySlider(dragSetting, event.x(), dragX, dragW);
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragSetting = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int pw = panelWidth();
        int startX = startX(pw);
        for (int i = 0; i < CATS.length; i++) {
            int px = startX + i * (pw + 6);
            if (x >= px && x < px + pw) {
                scroll[i] -= (float) scrollY * 16f;
                if (scroll[i] < 0) scroll[i] = 0;
                return true;
            }
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    private static void applySlider(Feature.Setting s, double mx, int x, int w) {
        double f = Math.max(0, Math.min(1, (mx - x) / Math.max(1, w)));
        s.set(s.min + f * (s.max - s.min));
    }

    // ---------------------------------------------------------------- layout

    private int panelWidth() {
        return Math.max(80, Math.min(124, (this.width - 12 - (CATS.length - 1) * 6) / CATS.length));
    }

    private int startX(int pw) {
        int total = CATS.length * pw + (CATS.length - 1) * 6;
        return Math.max(2, (this.width - total) / 2);
    }

    private void addHit(int x1, int y1, int x2, int y2, int top, int bottom, Action a) {
        int cy1 = Math.max(y1, top);
        int cy2 = Math.min(y2, bottom);
        if (cy2 > cy1) hits.add(new Hit(x1, cy1, x2, cy2, a));
    }

    private boolean matches(Feature f) {
        return query.isEmpty() || f.name.toLowerCase().contains(query)
                || f.description.toLowerCase().contains(query);
    }

    // ---------------------------------------------------------------- render

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        hits.clear();
        hoverDesc = "";
        double t = System.nanoTime() / 1.0e9;

        drawSpace(g, t);

        Feature gui = Features.get("clickgui");
        float opacity = gui != null ? (float) gui.s("Panel Opacity").value : 0.82f;

        // title
        String title = "COCONUT CLIENT";
        int tx = 10;
        for (int i = 0; i < title.length(); i++) {
            String ch = String.valueOf(title.charAt(i));
            g.drawString(this.font, ch, tx, 8, Gfx.rainbow(i * 0.05f));
            tx += this.font.width(ch);
        }
        g.drawString(this.font, "Right Shift to close   |   left click = toggle   right click = settings", 10, 19, 0xFF7C84B0);

        int pw = panelWidth();
        int startX = startX(pw);
        int top = 34;
        int bottom = this.height - 30;
        for (int i = 0; i < CATS.length; i++) {
            drawPanel(g, i, startX + i * (pw + 6), top, pw, bottom, mouseX, mouseY, opacity);
        }

        drawFooter(g, mouseX, mouseY);

        super.render(g, mouseX, mouseY, delta);
    }

    private int themeTop() {
        Feature gui = Features.get("clickgui");
        int th = gui != null ? gui.s("Theme").asInt() : 0;
        return switch (th) {
            case 1 -> 0xFF0B0221;
            case 2 -> 0xFF03120F;
            case 3 -> 0xFF140505;
            default -> 0xFF04061A;
        };
    }

    private int themeBottom() {
        Feature gui = Features.get("clickgui");
        int th = gui != null ? gui.s("Theme").asInt() : 0;
        return switch (th) {
            case 1 -> 0xFF3A0B3F;
            case 2 -> 0xFF0B3A4A;
            case 3 -> 0xFF4A1A05;
            default -> 0xFF1B0B3A;
        };
    }

    private void drawSpace(GuiGraphics g, double t) {
        int w = this.width;
        int h = this.height;
        Feature gui = Features.get("clickgui");
        boolean stars = gui == null || gui.s("Stars").on();
        boolean planets = gui == null || gui.s("Planets").on();
        boolean shooting = gui == null || gui.s("Shooting Stars").on();
        double speed = gui != null ? gui.s("Star Speed").value : 1.0;

        g.fillGradient(0, 0, w, h, themeTop(), themeBottom());

        // soft nebula clouds
        int c1 = Gfx.alpha(Gfx.lerp(themeBottom(), 0xFFFF4DA6, 0.5f), 0x16);
        int c2 = Gfx.alpha(Gfx.lerp(themeBottom(), 0xFF4DA3FF, 0.5f), 0x14);
        Gfx.circle(g, (int) (w * 0.25), (int) (h * 0.35), (int) (h * 0.35), c1);
        Gfx.circle(g, (int) (w * 0.75), (int) (h * 0.7), (int) (h * 0.4), c2);

        if (planets) {
            int py = (int) (h * 0.78 + Math.sin(t * 0.3) * 3);
            Gfx.circle(g, (int) (w * 0.10), py, 46, 0xFF5B3FD6);
            Gfx.circle(g, (int) (w * 0.10) - 10, py - 10, 30, 0x407F6BFF);
            Gfx.circle(g, (int) (w * 0.10) + 14, py + 14, 24, 0x55120A3A);
            int py2 = (int) (h * 0.2 + Math.cos(t * 0.25) * 3);
            Gfx.circle(g, (int) (w * 0.92), py2, 22, 0xFFE8803A);
            Gfx.circle(g, (int) (w * 0.92) - 5, py2 - 5, 14, 0x40FFD9A0);
            Gfx.circle(g, (int) (w * 0.92) + 7, py2 + 7, 12, 0x40300A00);
        }

        if (stars) {
            for (int i = 0; i < STARS; i++) {
                double fx = (sx[i] + t * 0.004 * speed * sd[i]) % 1.0;
                int x = (int) (fx * w);
                int y = (int) (sy[i] * h);
                double tw = Math.sin(t * 2.0 + sp[i]);
                int a = (int) (90 + 160 * sd[i] * (0.5 + 0.5 * tw * tw));
                int col = Gfx.alpha(0xFFFFFFFF, Math.min(255, a));
                if (sd[i] > 0.85f) {
                    g.fill(x - 1, y, x + 2, y + 1, col);
                    g.fill(x, y - 1, x + 1, y + 2, col);
                } else if (sd[i] > 0.5f) {
                    g.fill(x, y, x + 2, y + 2, col);
                } else {
                    g.fill(x, y, x + 1, y + 1, col);
                }
            }
        }

        if (shooting) {
            if (t > shootNext) {
                shootStart = t;
                shootNext = t + 3 + rnd.nextDouble() * 5;
                shootX = rnd.nextFloat() * w * 0.7f;
                shootY = rnd.nextFloat() * h * 0.4f;
            }
            double k = (t - shootStart) / 0.9;
            if (k >= 0 && k <= 1) {
                for (int i = 0; i < 16; i++) {
                    double kk = k - i * 0.012;
                    if (kk < 0) break;
                    int x = (int) (shootX + kk * w * 0.45);
                    int y = (int) (shootY + kk * h * 0.3);
                    int a = (int) (255 * (1 - i / 16.0) * (1 - k * 0.5));
                    g.fill(x, y, x + 2, y + 2, Gfx.alpha(0xFFDDEEFF, a));
                }
            }
        }
    }

    private void drawPanel(GuiGraphics g, int ci, int px, int py, int pw, int bottom, int mx, int my, float opacity) {
        Feature.Category cat = CATS[ci];
        List<Feature> list = new ArrayList<>();
        int enabled = 0;
        for (Feature f : Features.in(cat)) {
            if (f.isEnabled()) enabled++;
            if (matches(f)) list.add(f);
        }
        for (Feature f : list) {
            float target = f.expanded ? 1f : 0f;
            f.anim += (target - f.anim) * 0.3f;
            if (Math.abs(target - f.anim) < 0.02f) f.anim = target;
        }

        int content = 0;
        for (Feature f : list) content += ROW + (int) (f.settings.size() * SROW * f.anim);
        int maxBody = Math.max(0, bottom - py - HEADER);
        int bodyH = Math.min(content, maxBody);
        float maxScroll = Math.max(0, content - bodyH);
        if (scroll[ci] > maxScroll) scroll[ci] = maxScroll;

        int bodyTop = py + HEADER;
        int bodyBot = bodyTop + bodyH;

        g.fill(px - 1, py - 1, px + pw + 1, bodyBot + 1, Gfx.alpha(cat.color, 0x60));
        g.fill(px, py, px + pw, bodyBot, Gfx.alpha(0xFF0A0C1E, (int) (opacity * 255)));
        g.fill(px, py, px + pw, bodyTop, Gfx.alpha(cat.color, 0x55));
        g.fill(px, bodyTop - 2, px + pw, bodyTop, cat.color);
        g.drawString(this.font, cat.label, px + 6, py + 5, 0xFFFFFFFF);
        String cnt = enabled + "/" + Features.in(cat).size();
        g.drawString(this.font, cnt, px + pw - 6 - this.font.width(cnt), py + 5, 0xFFC9CDE8);

        if (bodyH <= 0) return;
        g.enableScissor(px, bodyTop, px + pw, bodyBot);
        int y = bodyTop - (int) scroll[ci];
        for (Feature f : list) {
            boolean over = mx >= px && mx < px + pw && my >= Math.max(y, bodyTop) && my < Math.min(y + ROW, bodyBot);
            if (over) hoverDesc = f.name + ": " + f.description;
            boolean on = f.isEnabled();
            int bg = on ? Gfx.alpha(cat.color, over ? 0x90 : 0x68) : (over ? 0x40FFFFFF : 0x14FFFFFF);
            g.fill(px + 2, y + 1, px + pw - 2, y + ROW - 1, bg);
            if (on) g.fill(px + 2, y + 1, px + 4, y + ROW - 1, cat.color);
            g.drawString(this.font, f.name, px + 8, y + 4, on ? 0xFFFFFFFF : 0xFFB8BCD6);
            if (!f.settings.isEmpty()) {
                String ind = f.expanded ? "-" : "+";
                g.drawString(this.font, ind, px + pw - 10, y + 4, 0xFFC9CDE8);
            }
            final Feature ff = f;
            addHit(px + 2, y, px + pw - 2, y + ROW, bodyTop, bodyBot, (btn, x) -> {
                if (btn == 0) ff.toggle();
                else if (btn == 1 && !ff.settings.isEmpty()) ff.expanded = !ff.expanded;
            });
            y += ROW;

            int visible = (int) (f.settings.size() * SROW * f.anim);
            if (visible > 0) {
                g.enableScissor(px, Math.max(bodyTop, y), px + pw, Math.min(bodyBot, y + visible));
                int sy = y;
                for (Feature.Setting s : f.settings) {
                    drawSetting(g, cat, f, s, px + 5, sy, pw - 10, mx, my, bodyTop, bodyBot, f.anim >= 0.95f);
                    sy += SROW;
                }
                g.disableScissor();
                y += visible;
            }
        }
        g.disableScissor();
    }

    private void drawSetting(GuiGraphics g, Feature.Category cat, Feature f, Feature.Setting s,
                             int x, int y, int w, int mx, int my, int top, int bottom, boolean active) {
        boolean over = mx >= x && mx < x + w && my >= Math.max(y, top) && my < Math.min(y + SROW - 1, bottom);
        g.fill(x, y, x + w, y + SROW - 1, over ? 0x30FFFFFF : 0x1CFFFFFF);
        String val = s.display();
        if (s.options == null && !s.bool) {
            double frac = (s.value - s.min) / (s.max - s.min);
            g.fill(x, y, x + (int) (w * Math.max(0, Math.min(1, frac))), y + SROW - 1, Gfx.alpha(cat.color, 0x80));
        }
        g.drawString(this.font, s.name, x + 3, y + 2, 0xFFE4E6F5);
        int vc = 0xFFFFFFFF;
        if (s.bool) vc = s.on() ? 0xFF3DDC97 : 0xFFFF6B81;
        g.drawString(this.font, val, x + w - 3 - this.font.width(val), y + 2, vc);

        if (!active) return;
        final int fx = x;
        final int fw = w;
        addHit(x, y, x + w, y + SROW - 1, top, bottom, (btn, mouseX) -> {
            if (s.options != null || s.bool) {
                if (btn == 1) s.lower();
                else s.raise();
            } else if (btn == 0) {
                dragSetting = s;
                dragX = fx;
                dragW = fw;
                applySlider(s, mouseX, fx, fw);
            } else if (btn == 1) {
                s.lower();
            }
        });
    }

    private void drawFooter(GuiGraphics g, int mx, int my) {
        int h = this.height;
        g.fill(0, h - 24, this.width, h, 0xA005061A);
        g.fill(0, h - 24, this.width, h - 23, 0x40FFFFFF);

        String text = System.currentTimeMillis() < statusUntil ? status : hoverDesc;
        if (this.font.width(text) > this.width - 280) {
            text = this.font.plainSubstrByWidth(text, this.width - 290) + "...";
        }
        g.drawString(this.font, text, 8, h - 16, 0xFFC9CDE8);

        int y = h - 20;
        int x = this.width - 8;
        x -= 40;
        button(g, x, y, 40, "Load", mx, my, () -> {
            boolean ok = Features.loadProfile(profile);
            setStatus(ok ? "Loaded profile " + profile : "Profile " + profile + " is empty - save it first");
        });
        x -= 44;
        button(g, x, y, 40, "Save", mx, my, () -> {
            boolean ok = Features.saveProfile(profile);
            setStatus(ok ? "Saved profile " + profile : "Could not save profile " + profile);
        });
        x -= 16;
        button(g, x, y, 14, ">", mx, my, () -> profile = profile % 5 + 1);
        String label = "Profile " + profile;
        x -= this.font.width(label) + 8;
        g.drawString(this.font, label, x + 4, y + 3, 0xFFFFFFFF);
        x -= 16;
        button(g, x, y, 14, "<", mx, my, () -> profile = (profile + 3) % 5 + 1);
    }

    private void setStatus(String s) {
        status = s;
        statusUntil = System.currentTimeMillis() + 3000;
    }

    private void button(GuiGraphics g, int x, int y, int w, String label, int mx, int my, Runnable r) {
        boolean over = mx >= x && mx < x + w && my >= y && my < y + 14;
        g.fill(x, y, x + w, y + 14, over ? 0xA07B5CFF : 0x707B5CFF);
        g.fill(x, y, x + w, y + 1, 0x60FFFFFF);
        g.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + 3, 0xFFFFFFFF);
        hits.add(new Hit(x, y, x + w, y + 14, (btn, m) -> {
            if (btn == 0) r.run();
        }));
    }
}
