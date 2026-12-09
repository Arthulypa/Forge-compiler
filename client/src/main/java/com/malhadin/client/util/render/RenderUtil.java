package com.malhadin.client.util.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Primitivas 2D da 1.8.9 (GL11 imediato + GlStateManager, LWJGL 2).
 *
 * <p>Anti-aliasing sem shader: cada forma é um miolo (fan) cercado por um anel de
 * 1px cujo alpha cai a zero na borda. Funciona em qualquer GPU, inclusive integradas
 * fracas, e funciona também com cores translúcidas. Tudo em coordenadas do
 * {@link ScaledResolution} (as mesmas do {@code GuiScreen}).</p>
 *
 * <p>Chame {@link #beginFrame()} uma vez por frame de GUI antes de desenhar.</p>
 */
public final class RenderUtil {

    private static final int MAX_SEGMENTS = 16;
    private static final int MAX_POINTS = 4 * (MAX_SEGMENTS + 1);
    private static final int SLOTS = 4;

    private static final float[][] COS = new float[MAX_SEGMENTS + 1][];
    private static final float[][] SIN = new float[MAX_SEGMENTS + 1][];
    private static final float[][] PX = new float[SLOTS][MAX_POINTS];
    private static final float[][] PY = new float[SLOTS][MAX_POINTS];

    private static final Deque<int[]> SCISSORS = new ArrayDeque<int[]>();

    private static int guiScale = 2;
    private static int displayHeight = 480;
    private static float transformCx;
    private static float transformCy;
    private static float transformScale = 1.0f;

    private RenderUtil() {
    }

    // ------------------------------------------------------------------ frame

    /** Atualiza o fator de escala da GUI e a altura da tela (usados por scissor e linhas). */
    public static void beginFrame() {
        Minecraft mc = Minecraft.getMinecraft();
        guiScale = new ScaledResolution(mc).getScaleFactor();
        displayHeight = mc.displayHeight;
    }

    /**
     * Informa que a GUI está sendo desenhada com {@code translate(cx,cy) scale(s) translate(-cx,-cy)},
     * para o scissor (que ignora transformações do GL) cair no lugar certo. Use scale 1 para desligar.
     */
    public static void setScissorTransform(float cx, float cy, float scale) {
        transformCx = cx;
        transformCy = cy;
        transformScale = scale;
    }

    public static int getGuiScale() {
        return guiScale;
    }

    // ------------------------------------------------------------------ formas

    public static void rect(float x, float y, float w, float h, int color) {
        begin();
        setColor(color);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x, y + h);
        GL11.glVertex2f(x + w, y + h);
        GL11.glVertex2f(x + w, y);
        GL11.glVertex2f(x, y);
        GL11.glEnd();
        end();
    }

    /** Retângulo com cantos arredondados e bordas suavizadas. */
    public static void roundedRect(float x, float y, float w, float h, float radius, int color) {
        float r = clampRadius(w, h, radius);
        int seg = segmentsFor(r + 0.5f);
        int n = path(0, x + 0.5f, y + 0.5f, w - 1.0f, h - 1.0f, r - 0.5f, seg);
        path(1, x - 0.5f, y - 0.5f, w + 1.0f, h + 1.0f, r + 0.5f, seg);
        begin();
        fan(0, n, x + w / 2.0f, y + h / 2.0f, color);
        strip(0, color, 1, transparent(color), n);
        end();
    }

    /** Somente a borda (anel de {@code thickness} px por dentro do retângulo), suavizada. */
    public static void roundedRectOutline(float x, float y, float w, float h, float radius, float thickness, int color) {
        float r = clampRadius(w, h, radius);
        int seg = segmentsFor(r + 0.5f);
        float t = Math.max(0.5f, thickness);
        int n = inset(0, x, y, w, h, r, -0.5f, seg);
        inset(1, x, y, w, h, r, 0.5f, seg);
        inset(2, x, y, w, h, r, t - 0.5f, seg);
        inset(3, x, y, w, h, r, t + 0.5f, seg);
        int clear = transparent(color);
        begin();
        strip(0, clear, 1, color, n);
        strip(1, color, 2, color, n);
        strip(2, color, 3, clear, n);
        end();
    }

    /** Sombra suave ao redor de um retângulo (anel com queda de alpha em duas etapas). */
    public static void shadow(float x, float y, float w, float h, float radius, float blur, int color) {
        float r = clampRadius(w, h, radius);
        int seg = segmentsFor(r + blur);
        int n = inset(0, x, y, w, h, r, 0.0f, seg);
        inset(1, x, y, w, h, r, -blur * 0.4f, seg);
        inset(2, x, y, w, h, r, -blur, seg);
        int mid = com.malhadin.client.util.ColorUtil.multiplyAlpha(color, 0.35f);
        begin();
        strip(0, color, 1, mid, n);
        strip(1, mid, 2, transparent(color), n);
        end();
    }

    public static void circle(float cx, float cy, float radius, int color) {
        roundedRect(cx - radius, cy - radius, radius * 2.0f, radius * 2.0f, radius, color);
    }

    /** Gradiente com uma cor por canto: topo-esquerdo, topo-direito, baixo-direito, baixo-esquerdo. */
    public static void gradientRect(float x, float y, float w, float h, int tl, int tr, int br, int bl) {
        begin();
        GL11.glBegin(GL11.GL_QUADS);
        setColor(bl);
        GL11.glVertex2f(x, y + h);
        setColor(br);
        GL11.glVertex2f(x + w, y + h);
        setColor(tr);
        GL11.glVertex2f(x + w, y);
        setColor(tl);
        GL11.glVertex2f(x, y);
        GL11.glEnd();
        end();
    }

    /** Linha suavizada; {@code width} em unidades da GUI. */
    public static void line(float x1, float y1, float x2, float y2, float width, int color) {
        begin();
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);
        GL11.glLineWidth(Math.max(1.0f, width * guiScale));
        setColor(color);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex2f(x1, y1);
        GL11.glVertex2f(x2, y2);
        GL11.glEnd();
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        end();
    }

    // ------------------------------------------------------------------ scissor

    /** Recorta o desenho à área dada (em unidades da GUI). Aceita aninhamento: use {@link #popScissor()}. */
    public static void pushScissor(float x, float y, float w, float h) {
        float s = transformScale;
        float x1 = transformCx + (x - transformCx) * s;
        float y1 = transformCy + (y - transformCy) * s;
        float x2 = transformCx + (x + w - transformCx) * s;
        float y2 = transformCy + (y + h - transformCy) * s;

        int left = Math.round(x1 * guiScale);
        int right = Math.round(x2 * guiScale);
        int top = displayHeight - Math.round(y2 * guiScale);
        int bottom = displayHeight - Math.round(y1 * guiScale);
        int[] rect = {left, top, right, bottom};

        if (!SCISSORS.isEmpty()) {
            int[] parent = SCISSORS.peek();
            rect[0] = Math.max(rect[0], parent[0]);
            rect[1] = Math.max(rect[1], parent[1]);
            rect[2] = Math.min(rect[2], parent[2]);
            rect[3] = Math.min(rect[3], parent[3]);
        } else {
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
        }
        SCISSORS.push(rect);
        applyScissor(rect);
    }

    public static void popScissor() {
        if (SCISSORS.isEmpty()) {
            return;
        }
        SCISSORS.pop();
        if (SCISSORS.isEmpty()) {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        } else {
            applyScissor(SCISSORS.peek());
        }
    }

    private static void applyScissor(int[] r) {
        GL11.glScissor(r[0], r[1], Math.max(0, r[2] - r[0]), Math.max(0, r[3] - r[1]));
    }

    // ------------------------------------------------------------------ internos

    private static void begin() {
        GlStateManager.enableBlend();
        GlStateManager.disableTexture2D();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
    }

    private static void end() {
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private static void setColor(int argb) {
        GL11.glColor4f(((argb >> 16) & 0xFF) / 255.0f, ((argb >> 8) & 0xFF) / 255.0f,
                (argb & 0xFF) / 255.0f, ((argb >>> 24) & 0xFF) / 255.0f);
    }

    private static int transparent(int argb) {
        return argb & 0x00FFFFFF;
    }

    private static void fan(int slot, int n, float cx, float cy, int color) {
        setColor(color);
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        GL11.glVertex2f(cx, cy);
        for (int i = 0; i < n; i++) {
            GL11.glVertex2f(PX[slot][i], PY[slot][i]);
        }
        GL11.glVertex2f(PX[slot][0], PY[slot][0]);
        GL11.glEnd();
    }

    private static void strip(int slotA, int colorA, int slotB, int colorB, int n) {
        GL11.glBegin(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= n; i++) {
            int k = i == n ? 0 : i;
            setColor(colorA);
            GL11.glVertex2f(PX[slotA][k], PY[slotA][k]);
            setColor(colorB);
            GL11.glVertex2f(PX[slotB][k], PY[slotB][k]);
        }
        GL11.glEnd();
    }

    /** Caminho do retângulo recuado em {@code offset} px (negativo = expandido), com raio ajustado. */
    private static int inset(int slot, float x, float y, float w, float h, float r, float offset, int seg) {
        return path(slot, x + offset, y + offset, w - 2.0f * offset, h - 2.0f * offset, r - offset, seg);
    }

    private static int path(int slot, float x, float y, float w, float h, float radius, int seg) {
        float ww = Math.max(0.0f, w);
        float hh = Math.max(0.0f, h);
        float r = Math.max(0.0f, Math.min(radius, Math.min(ww, hh) / 2.0f));
        float[] cos = cosTable(seg);
        float[] sin = sinTable(seg);
        float[] xs = PX[slot];
        float[] ys = PY[slot];
        float rx = x + ww - r;
        float lx = x + r;
        float ty = y + r;
        float by = y + hh - r;
        int idx = 0;
        for (int k = 0; k <= seg; k++) { // canto superior direito
            xs[idx] = rx + r * sin[k];
            ys[idx++] = ty - r * cos[k];
        }
        for (int k = 0; k <= seg; k++) { // inferior direito
            xs[idx] = rx + r * cos[k];
            ys[idx++] = by + r * sin[k];
        }
        for (int k = 0; k <= seg; k++) { // inferior esquerdo
            xs[idx] = lx - r * sin[k];
            ys[idx++] = by + r * cos[k];
        }
        for (int k = 0; k <= seg; k++) { // superior esquerdo
            xs[idx] = lx - r * cos[k];
            ys[idx++] = ty - r * sin[k];
        }
        return idx;
    }

    private static float clampRadius(float w, float h, float r) {
        return Math.max(0.0f, Math.min(r, Math.min(w, h) / 2.0f));
    }

    private static int segmentsFor(float radius) {
        return Math.max(2, Math.min(MAX_SEGMENTS, (int) Math.ceil(radius * 0.9f)));
    }

    private static float[] cosTable(int seg) {
        ensureTables(seg);
        return COS[seg];
    }

    private static float[] sinTable(int seg) {
        ensureTables(seg);
        return SIN[seg];
    }

    private static void ensureTables(int seg) {
        if (COS[seg] != null) {
            return;
        }
        float[] c = new float[seg + 1];
        float[] s = new float[seg + 1];
        for (int k = 0; k <= seg; k++) {
            double a = (Math.PI / 2.0) * k / seg;
            c[k] = (float) Math.cos(a);
            s[k] = (float) Math.sin(a);
        }
        COS[seg] = c;
        SIN[seg] = s;
    }
}
