package com.malhadin.client.ui.clickgui;

import com.malhadin.client.ClientCore;
import com.malhadin.client.module.Category;
import com.malhadin.client.module.Module;
import com.malhadin.client.ui.ClickGuiModule;
import com.malhadin.client.ui.Theme;
import com.malhadin.client.ui.UiDraw;
import com.malhadin.client.util.Animation;
import com.malhadin.client.util.ColorUtil;
import com.malhadin.client.util.Easing;
import com.malhadin.client.util.SmoothValue;
import com.malhadin.client.util.render.FontUtil;
import com.malhadin.client.util.render.RenderUtil;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * ClickGUI no estilo do protótipo: janela com barra lateral (perfil, categorias, Configurações e
 * Edit HUD), cabeçalho com busca e grade de cards quadrados. Clicar na parte grande do card abre
 * as configurações do módulo; o switch liga e desliga.
 *
 * <p>Esta classe só lê e altera o estado de {@code module}/{@code setting}. Todo desenho passa por
 * {@code util.render}.</p>
 */
public final class ClickGuiScreen extends GuiScreen {

    private static final float SIDEBAR_W = 112.0f;
    private static final float HEADER_H = 44.0f;
    private static final float PAD = 12.0f;
    private static final float GAP = 10.0f;
    private static final float MIN_CARD = 112.0f;
    private static final float NAV_H = 18.0f;
    private static final float NAV_GAP = 3.0f;
    private static final float BTN_H = 20.0f;

    private final ClientCore core;
    private final ClickGuiModule guiModule;
    private final Runnable onEditHud;

    private final Category[] categories = Category.values();
    private final SmoothValue[] navSelected = new SmoothValue[categories.length + 1];
    private final SmoothValue[] navHover = new SmoothValue[categories.length + 1];
    private final SmoothValue editHover = new SmoothValue(0.0f, 14.0f);
    private final SmoothValue configHover = new SmoothValue(0.0f, 14.0f);
    private final SmoothValue backHover = new SmoothValue(0.0f, 14.0f);
    private final SmoothValue gridScroll = new SmoothValue(0.0f, 16.0f);
    private final Animation openAnim = new Animation(0.26f, false);
    private final Animation headerSwitch = new Animation(0.22f, false);
    private final SearchField search = new SearchField();
    private final Map<Module, ModuleCard> cards = new LinkedHashMap<Module, ModuleCard>();
    private final List<ModuleCard> drawnCards = new ArrayList<ModuleCard>();

    private Category category;
    private Module openModule;
    private SettingsView settingsView;
    private float gridScrollTarget;
    private String lastFilter = "";
    private long lastNanos;

    private float scale = 1.0f;
    private float pivotX;
    private float pivotY;

    private float wx;
    private float wy;
    private float ww;
    private float wh;
    private float cx;
    private float cy;
    private float cw;
    private float ch;

    /**
     * @param onEditHud ação do botão Edit HUD; {@code null} deixa o botão desativado (editor ainda não existe)
     */
    public ClickGuiScreen(ClientCore core, ClickGuiModule guiModule, Runnable onEditHud) {
        this.core = core;
        this.guiModule = guiModule;
        this.onEditHud = onEditHud;
        for (int i = 0; i < navSelected.length; i++) {
            navSelected[i] = new SmoothValue(i == 0 ? 1.0f : 0.0f, 14.0f);
            navHover[i] = new SmoothValue(0.0f, 14.0f);
        }
        openAnim.setForward(true);
    }

    // ------------------------------------------------------------------ ciclo de vida

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        lastNanos = System.nanoTime();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        core.getConfigManager().flush();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    // ------------------------------------------------------------------ modelo

    private List<Module> listedModules() {
        List<Module> result = new ArrayList<Module>();
        for (Module module : core.getModuleManager().getModules()) {
            if (module.isToggleable()) {
                result.add(module);
            }
        }
        return result;
    }

    private List<Module> filteredModules() {
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        List<Module> result = new ArrayList<Module>();
        for (Module module : listedModules()) {
            if (category != null && module.getCategory() != category) {
                continue;
            }
            if (!query.isEmpty() && !module.getName().toLowerCase(Locale.ROOT).contains(query)
                    && !module.getDescription().toLowerCase(Locale.ROOT).contains(query)) {
                continue;
            }
            result.add(module);
        }
        return result;
    }

    private int countIn(Category cat) {
        int n = 0;
        for (Module module : listedModules()) {
            if (cat == null || module.getCategory() == cat) {
                n++;
            }
        }
        return n;
    }

    private int activeCount() {
        int n = 0;
        for (Module module : listedModules()) {
            if (module.isEnabled()) {
                n++;
            }
        }
        return n;
    }

    private void selectCategory(Category cat) {
        category = cat;
        closeSettings();
        gridScrollTarget = 0.0f;
        gridScroll.snap(0.0f);
    }

    private void openSettings(Module module) {
        openModule = module;
        settingsView = new SettingsView(module);
        search.setFocused(false);
    }

    private void closeSettings() {
        openModule = null;
        settingsView = null;
    }

    private void closeGui() {
        mc.displayGuiScreen(null);
    }

    // ------------------------------------------------------------------ layout

    private void layout() {
        ww = Math.min(width - 16.0f, 620.0f);
        wh = Math.min(height - 16.0f, 400.0f);
        wx = (width - ww) / 2.0f;
        wy = (height - wh) / 2.0f;
        cx = wx + SIDEBAR_W;
        cy = wy + HEADER_H + 1.0f;
        cw = ww - SIDEBAR_W;
        ch = wh - HEADER_H - 1.0f;
    }

    private float navY(int index) {
        return wy + 66.0f + index * (NAV_H + NAV_GAP);
    }

    private float editY() {
        return wy + wh - 8.0f - BTN_H;
    }

    private float configY() {
        return editY() - 4.0f - BTN_H;
    }

    private float searchX() {
        return wx + ww - PAD - 112.0f;
    }

    private float localX(float x) {
        return pivotX + (x - pivotX) / scale;
    }

    private float localY(float y) {
        return pivotY + (y - pivotY) / scale;
    }

    // ------------------------------------------------------------------ desenho

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastNanos) / 1.0e9f);
        lastNanos = now;
        boolean animations = guiModule.areAnimationsEnabled();
        if (!animations) {
            dt = 10.0f;
        }

        RenderUtil.beginFrame();
        layout();
        openAnim.update(dt);
        float p = openAnim.progress();

        RenderUtil.rect(0, 0, width, height, ((int) (0x8C * p)) << 24);

        scale = animations ? 0.9f + 0.1f * Easing.OUT_BACK.apply(p) : 1.0f;
        pivotX = width / 2.0f;
        pivotY = height / 2.0f;
        float mx = localX(mouseX);
        float my = localY(mouseY);

        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(pivotX, pivotY, 0.0f);
            GlStateManager.scale(scale, scale, 1.0f);
            GlStateManager.translate(-pivotX, -pivotY, 0.0f);
            RenderUtil.setScissorTransform(pivotX, pivotY, scale);

            drawWindow();
            drawSidebar(mx, my, dt);
            drawHeader(mx, my, dt);
            drawContent(mx, my, dt);
        } finally {
            GlStateManager.popMatrix();
            RenderUtil.setScissorTransform(0.0f, 0.0f, 1.0f);
        }
    }

    private void drawWindow() {
        RenderUtil.shadow(wx, wy, ww, wh, 12.0f, 18.0f, Theme.SHADOW);
        RenderUtil.roundedRect(wx, wy, ww, wh, 12.0f, Theme.BORDER);
        RenderUtil.roundedRect(wx + 1, wy + 1, ww - 2, wh - 2, 11.0f, Theme.BG_WINDOW);

        RenderUtil.pushScissor(wx, wy, SIDEBAR_W, wh);
        RenderUtil.roundedRect(wx + 1, wy + 1, ww - 2, wh - 2, 11.0f, Theme.BG_SIDEBAR);
        RenderUtil.popScissor();
        RenderUtil.rect(wx + SIDEBAR_W - 1, wy + 1, 1, wh - 2, Theme.BORDER);
    }

    private void drawSidebar(float mx, float my, float dt) {
        float px = wx + 8;
        float pw = SIDEBAR_W - 16;

        // perfil
        float py = wy + 8;
        RenderUtil.roundedRect(px, py, pw, 32, 8, Theme.ROW_BORDER);
        RenderUtil.roundedRect(px + 1, py + 1, pw - 2, 30, 7.5f, Theme.ROW_BG);
        RenderUtil.roundedRect(px + 5, py + 5, 22, 22, 6, 0xFF313847);
        RenderUtil.roundedRect(px + 6, py + 6, 20, 20, 5.5f, 0xFF1F2430);
        String user = mc.getSession().getUsername();
        String initials = user.length() > 2 ? user.substring(0, 2) : user;
        FontUtil.drawCentered(initials.toUpperCase(Locale.ROOT), px + 16, py + 12.4f, 0.85f, Theme.ACCENT_TEXT);
        RenderUtil.circle(px + 25.5f, py + 25.5f, 3.2f, Theme.ROW_BG);
        RenderUtil.circle(px + 25.5f, py + 25.5f, 2.2f, Theme.ONLINE);
        FontUtil.drawScaled(FontUtil.trim(user, pw - 38, 0.85f), px + 32, py + 8.5f, 0.85f, Theme.TEXT);
        FontUtil.drawScaled("v" + ClientCore.VERSION + "  Online", px + 32, py + 18.5f, 0.65f, Theme.TEXT_DIM);

        RenderUtil.rect(px, wy + 47, pw, 1, Theme.DIVIDER);
        FontUtil.drawScaled("CATEGORIAS", px + 4, wy + 55, 0.65f, Theme.TEXT_DIM);

        int selected = category == null ? 0 : category.ordinal() + 1;
        for (int i = 0; i < navSelected.length; i++) {
            float ny = navY(i);
            boolean hover = UiDraw.inside(mx, my, px, ny, pw, NAV_H);
            navHover[i].setTarget(hover ? 1.0f : 0.0f);
            navSelected[i].setTarget(i == selected ? 1.0f : 0.0f);
            navHover[i].update(dt);
            navSelected[i].update(dt);
            float hv = navHover[i].get();
            float sv = navSelected[i].get();

            if (hv > 0.01f) {
                RenderUtil.roundedRect(px, ny, pw, NAV_H, 6, ColorUtil.multiplyAlpha(0xFF171A21, hv * (1.0f - sv)));
            }
            if (sv > 0.01f) {
                RenderUtil.roundedRect(px, ny, pw, NAV_H, 6, ColorUtil.multiplyAlpha(Theme.ACCENT_SOFT_BORDER, sv));
                RenderUtil.roundedRect(px + 1, ny + 1, pw - 2, NAV_H - 2, 5.5f, ColorUtil.lerp(Theme.BG_SIDEBAR, Theme.ACCENT_SOFT, sv));
            }
            int textColor = ColorUtil.lerp(ColorUtil.lerp(Theme.TEXT_MUTED, Theme.TEXT, hv), Theme.ACCENT_LIGHT, sv);
            String label = i == 0 ? "Todos" : categories[i - 1].getDisplayName();
            FontUtil.drawScaled(label, px + 8, ny + (NAV_H - 7) / 2.0f, 0.85f, textColor);
            String count = String.valueOf(countIn(i == 0 ? null : categories[i - 1]));
            FontUtil.drawScaled(count, px + pw - 8 - FontUtil.width(count, 0.75f), ny + (NAV_H - 6.5f) / 2.0f, 0.75f,
                    ColorUtil.lerp(Theme.TEXT_DIM, Theme.ACCENT_TEXT, sv));
        }

        RenderUtil.rect(px, configY() - 6, pw, 1, Theme.DIVIDER);

        // botão Configurações
        float cby = configY();
        configHover.setTarget(UiDraw.inside(mx, my, px, cby, pw, BTN_H) ? 1.0f : 0.0f);
        configHover.update(dt);
        boolean configOpen = openModule == guiModule;
        RenderUtil.roundedRect(px, cby, pw, BTN_H, 6, configOpen ? Theme.ACCENT_SOFT_BORDER : Theme.ROW_BORDER);
        RenderUtil.roundedRect(px + 1, cby + 1, pw - 2, BTN_H - 2, 5.5f,
                ColorUtil.lerp(configOpen ? Theme.ACCENT_SOFT : Theme.ROW_BG, 0xFF1C2029, configHover.get()));
        FontUtil.drawCentered("Configurações", px + pw / 2.0f, cby + (BTN_H - 7) / 2.0f, 0.85f,
                configOpen ? Theme.ACCENT_LIGHT : Theme.TEXT_MUTED);

        // botão Edit HUD
        float eby = editY();
        boolean editEnabled = onEditHud != null;
        editHover.setTarget(editEnabled && UiDraw.inside(mx, my, px, eby, pw, BTN_H) ? 1.0f : 0.0f);
        editHover.update(dt);
        int editFill = ColorUtil.lerp(Theme.ACCENT, Theme.ACCENT_HOVER, editHover.get());
        if (!editEnabled) {
            editFill = 0xFF2B2D45;
        }
        RenderUtil.roundedRect(px, eby, pw, BTN_H, 6, editEnabled ? 0xFF7C7FF4 : 0xFF33355A);
        RenderUtil.roundedRect(px + 1, eby + 1, pw - 2, BTN_H - 2, 5.5f, editFill);
        FontUtil.drawCentered("Edit HUD", px + pw / 2.0f, eby + (BTN_H - 7) / 2.0f, 0.85f,
                editEnabled ? 0xFFFFFFFF : Theme.TEXT_DIM);
    }

    private void drawHeader(float mx, float my, float dt) {
        float hx = cx + PAD;
        RenderUtil.rect(hx, wy + HEADER_H, cw - PAD * 2, 1, Theme.DIVIDER);

        if (openModule == null) {
            String title = category == null ? "Todos os Módulos" : category.getDisplayName();
            FontUtil.drawScaled(title, hx, wy + 12, 1.15f, Theme.TEXT);
            int active = activeCount();
            String n = String.valueOf(active);
            FontUtil.drawScaled(n, hx, wy + 26, 0.8f, Theme.ACCENT_TEXT);
            FontUtil.drawScaled(active == 1 ? " módulo ativo" : " módulos ativos", hx + FontUtil.width(n, 0.8f), wy + 26, 0.8f, Theme.TEXT_DIM);
            search.draw(searchX(), wy + 13, 112, 18, dt);
            return;
        }

        float by = wy + 13;
        backHover.setTarget(UiDraw.inside(mx, my, hx, by, 18, 18) ? 1.0f : 0.0f);
        backHover.update(dt);
        UiDraw.chip(hx, by, 18, 18, ColorUtil.lerp(Theme.CHIP_BG, 0xFF232833, backHover.get()), Theme.CHIP_BORDER);
        int chevron = ColorUtil.lerp(Theme.TEXT_MUTED, Theme.TEXT, backHover.get());
        RenderUtil.line(hx + 10.5f, by + 5, hx + 6.5f, by + 9, 1.2f, chevron);
        RenderUtil.line(hx + 6.5f, by + 9, hx + 10.5f, by + 13, 1.2f, chevron);

        FontUtil.drawScaled(FontUtil.trim(openModule.getName(), cw - 120, 1.15f), hx + 26, wy + 12, 1.15f, Theme.TEXT);
        FontUtil.drawScaled(openModule.getCategory().getDisplayName(), hx + 26, wy + 26, 0.8f, Theme.TEXT_DIM);

        if (openModule.isToggleable()) {
            headerSwitch.setForward(openModule.isEnabled());
            headerSwitch.update(dt);
            float sx = wx + ww - PAD - 24;
            UiDraw.switchControl(sx, wy + 15, 24, 14, headerSwitch.progress());
            String status = openModule.isEnabled() ? "Ativado" : "Desativado";
            FontUtil.drawScaled(status, sx - 6 - FontUtil.width(status, 0.8f), wy + 18.6f, 0.8f,
                    openModule.isEnabled() ? Theme.ACCENT_LIGHT : Theme.TEXT_DIM);
        }
    }

    private void drawContent(float mx, float my, float dt) {
        boolean pointerInside = UiDraw.inside(mx, my, cx, cy, cw, ch);
        if (openModule != null && settingsView != null) {
            settingsView.draw(cx, cy, cw, ch - 1.0f, mx, my, dt);
            return;
        }

        drawnCards.clear();
        List<Module> modules = filteredModules();
        if (modules.isEmpty()) {
            String title = listedModules().isEmpty() ? "Nenhum módulo registrado ainda" : "Nenhum módulo encontrado";
            String sub = listedModules().isEmpty() ? "Os módulos aparecem aqui assim que forem criados." : "Tente outro nome ou categoria.";
            FontUtil.drawCentered(title, cx + cw / 2.0f, cy + ch / 2.0f - 10, 1.0f, Theme.TEXT_MUTED);
            FontUtil.drawCentered(sub, cx + cw / 2.0f, cy + ch / 2.0f + 3, 0.8f, Theme.TEXT_DIM);
            return;
        }

        int cols = Math.max(1, (int) ((cw - PAD * 2 + GAP) / (MIN_CARD + GAP)));
        float size = (cw - PAD * 2 - GAP * (cols - 1)) / cols;
        int rows = (modules.size() + cols - 1) / cols;
        float total = PAD * 2 + rows * size + (rows - 1) * GAP;
        float maxScroll = Math.max(0.0f, total - (ch - 1.0f));
        gridScrollTarget = Math.max(0.0f, Math.min(maxScroll, gridScrollTarget));
        gridScroll.setTarget(gridScrollTarget);
        gridScroll.update(dt);

        RenderUtil.pushScissor(cx, cy, cw, ch - 1.0f);
        for (int i = 0; i < modules.size(); i++) {
            Module module = modules.get(i);
            ModuleCard card = cards.get(module);
            if (card == null) {
                card = new ModuleCard(module);
                cards.put(module, card);
            }
            int row = i / cols;
            int col = i % cols;
            float x = cx + PAD + col * (size + GAP);
            float y = cy + PAD + row * (size + GAP) - gridScroll.get();
            card.draw(x, y, size, mx, my, pointerInside, dt);
            drawnCards.add(card);
        }
        if (maxScroll > 0.0f) {
            float trackH = ch - 13;
            float thumbH = Math.max(18.0f, trackH * (ch - 1.0f) / total);
            float thumbY = cy + 6 + (trackH - thumbH) * (gridScroll.get() / maxScroll);
            RenderUtil.roundedRect(cx + cw - 7, thumbY, 3, thumbH, 1.5f, 0xFF27272A);
        }
        RenderUtil.popScissor();
    }

    // ------------------------------------------------------------------ entrada

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        float mx = localX(mouseX);
        float my = localY(mouseY);
        float px = wx + 8;
        float pw = SIDEBAR_W - 16;

        for (int i = 0; i < navSelected.length; i++) {
            if (button == 0 && UiDraw.inside(mx, my, px, navY(i), pw, NAV_H)) {
                selectCategory(i == 0 ? null : categories[i - 1]);
                return;
            }
        }
        if (button == 0 && UiDraw.inside(mx, my, px, configY(), pw, BTN_H)) {
            if (openModule == guiModule) {
                closeSettings();
            } else {
                openSettings(guiModule);
            }
            return;
        }
        if (button == 0 && onEditHud != null && UiDraw.inside(mx, my, px, editY(), pw, BTN_H)) {
            onEditHud.run();
            return;
        }

        if (openModule != null) {
            float hx = cx + PAD;
            if (button == 0 && UiDraw.inside(mx, my, hx, wy + 13, 18, 18)) {
                closeSettings();
                return;
            }
            if (button == 0 && openModule.isToggleable()
                    && UiDraw.inside(mx, my, wx + ww - PAD - 24 - 4, wy + 15 - 4, 32, 22)) {
                openModule.toggle();
                return;
            }
            if (settingsView != null) {
                settingsView.mouseClicked(mx, my, button);
            }
            return;
        }

        search.setFocused(UiDraw.inside(mx, my, searchX(), wy + 13, 112, 18));
        if (search.isFocused() || !UiDraw.inside(mx, my, cx, cy, cw, ch)) {
            return;
        }
        for (ModuleCard card : drawnCards) {
            if (!card.contains(mx, my)) {
                continue;
            }
            if (button == 0 && card.overSwitch(mx, my)) {
                card.getModule().toggle();
            } else if (button == 0) {
                openSettings(card.getModule());
            }
            return;
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long timeSinceLastClick) {
        if (settingsView != null) {
            settingsView.mouseDragged(localX(mouseX), localY(mouseY));
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        if (settingsView != null) {
            settingsView.mouseReleased();
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) {
            return;
        }
        float notches = wheel > 0 ? -1.0f : 1.0f;
        if (settingsView != null) {
            settingsView.scrollBy(notches * 28.0f);
        } else {
            gridScrollTarget += notches * 36.0f;
        }
    }

    @Override
    protected void keyTyped(char typed, int keyCode) throws IOException {
        if (settingsView != null && settingsView.isListeningForKey()) {
            settingsView.keyTyped(keyCode);
            return;
        }
        if (search.isFocused()) {
            if (keyCode == Keyboard.KEY_ESCAPE || keyCode == Keyboard.KEY_RETURN) {
                search.setFocused(false);
                return;
            }
            if (search.keyTyped(typed, keyCode)) {
                if (!search.getText().equals(lastFilter)) {
                    lastFilter = search.getText();
                    gridScrollTarget = 0.0f;
                }
                return;
            }
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            if (openModule != null) {
                closeSettings();
            } else {
                closeGui();
            }
            return;
        }
        if (guiModule.getKeyCode() != Module.KEY_NONE && keyCode == guiModule.getKeyCode()) {
            closeGui();
        }
    }
}
