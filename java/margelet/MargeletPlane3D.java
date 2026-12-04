package org.telegram.margelet;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;

/**
 * Иконка Margelet в объёме: тот же скруглённый квадрат с самолётиком, только
 * толстый. Сам крутится, можно крутить пальцем.
 *
 * Первая версия была другой — я слепил из самолётика отдельную фигуру в
 * пространстве. Владелец сказал коротко и по делу: незачем, возьми готовый знак
 * и сделай его толстым. Он прав, знак у форка один.
 *
 * Считается на процессоре обычным холстом, без OpenGL. Причина простая: GL-
 * поверхность живёт отдельным слоем и лезет поверх соседей, а этот значок нужен
 * и в диалоге, и в шапке списка, по которому ездят строки. Треугольников тут
 * меньше сотни — рисовать их кистью дешевле, чем разбираться с порядком слоёв.
 *
 * Тело выпуклое, и это сильно упрощает дело: у выпуклой фигуры видимые грани
 * между собой не перекрываются вовсе. Значит, хватает отсечения отвёрнутых
 * граней, а сортировать тело не нужно. Наклейки самолёта рисуются после тела —
 * они лежат на грани, вместе с ней видны и вместе с ней пропадают.
 *
 * Сортировка по глубине тут была и оказалась неправильной: у плашки середина в
 * центре, у наклейки поднята вверх, а наклон фигуры уводит верх от зрителя
 * сильнее, чем наклейку поднимает её отступ от грани. Самолёт уходил «глубже»
 * плашки и закрашивался ею — в лоб не было видно ничего, вполоборота оставалось
 * одно крыло. Владелец это увидел, а я — нет, потому что на собственный рисунок
 * не посмотрел ни разу.
 */
public class MargeletPlane3D extends View {

    /** Половина толщины плашки: знак должен читаться и с ребра. */
    private static final float HALF_DEPTH = 0.15f;
    private static final float HALF_SIZE = 1.0f;
    private static final float CORNER = 0.24f;
    private static final int CORNER_STEPS = 8;
    private static final float CAM_Z = 3.4f;
    private static final float TILT = -10f;

    /** Цвет поля по умолчанию — тот же, что у иконки приложения. */
    private static final int FIELD = 0xFF8DD1B0;
    private static final int WING_LEFT = 0xFFFFFFFF;
    private static final int WING_RIGHT = 0xFFE8EEF8;
    private static final int KEEL = 0xFFCCD5E9;

    private static final float[] LIGHT = normalize(0.35f, 0.8f, 0.6f);

    /** Кусок поверхности: замкнутый многоугольник, своя нормаль, свой цвет. */
    private static final class Piece {
        final float[][] points;
        final float[] normal;
        final int color;
        /** Наклейка на грани: рисуется после тела, иначе тонет в нём. */
        final boolean decal;

        Piece(float[][] points, float[] normal, int color, boolean decal) {
            this.points = points;
            this.normal = normal;
            this.color = color;
            this.decal = decal;
        }
    }

    private final int field;
    private final int side;
    private final ArrayList<Piece> pieces = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    private float angle;
    private long lastFrame;
    private boolean spinning = true;
    private float lastX;
    private boolean dragging;

    public MargeletPlane3D(Context context) {
        this(context, FIELD);
    }

    /**
     * Цвет поля задаётся снаружи: значков в форке несколько и они разного
     * цвета. Рёбра берутся от него же — на восьмую часть темнее, иначе
     * толщина сливается с лицевой гранью.
     */
    public MargeletPlane3D(Context context, int color) {
        super(context);
        field = color;
        side = darker(color);
        // Заливка со швом в полпикселя: соседние грани одного цвета иначе
        // расходятся волоском от сглаживания.
        paint.setStyle(Paint.Style.FILL_AND_STROKE);
        paint.setStrokeWidth(1f);
        build();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastX = event.getX();
                dragging = true;
                spinning = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                if (dragging) {
                    // Полградуса на точку экрана: вращение поспевает за пальцем
                    // и не срывается в юлу от дрожи руки.
                    angle += (event.getX() - lastX) * 0.5f;
                    lastX = event.getX();
                }
                return true;
            default:
                dragging = false;
                spinning = true;
                return true;
        }
    }

    // ------------------------------------------------------------------ сборка

    /** Контур скруглённого квадрата, против часовой стрелки. */
    private static ArrayList<float[]> outline() {
        final ArrayList<float[]> points = new ArrayList<>();
        final float s = HALF_SIZE - CORNER;
        final float[][] centers = {{s, s}, {-s, s}, {-s, -s}, {s, -s}};
        final float[] starts = {0f, 90f, 180f, 270f};
        for (int c = 0; c < 4; c++) {
            for (int i = 0; i <= CORNER_STEPS; i++) {
                final double a = Math.toRadians(starts[c] + 90.0 * i / CORNER_STEPS);
                points.add(new float[]{
                        centers[c][0] + (float) Math.cos(a) * CORNER,
                        centers[c][1] + (float) Math.sin(a) * CORNER
                });
            }
        }
        return points;
    }

    private void build() {
        pieces.clear();
        final ArrayList<float[]> ring = outline();
        final int n = ring.size();

        // Лицевая грань одним многоугольником, изнанка — тем же контуром в
        // обратную сторону.
        final float[][] front = new float[n][];
        final float[][] back = new float[n][];
        for (int i = 0; i < n; i++) {
            final float[] p = ring.get(i);
            front[i] = new float[]{p[0], p[1], HALF_DEPTH};
            back[n - 1 - i] = new float[]{p[0], p[1], -HALF_DEPTH};
        }
        pieces.add(new Piece(front, new float[]{0, 0, 1}, field, false));
        pieces.add(new Piece(back, new float[]{0, 0, -1}, field, false));

        // Рёбра: по четырёхугольнику на отрезок контура. Своя нормаль наружу —
        // она и делает толщину видимой.
        for (int i = 0; i < n; i++) {
            final float[] p1 = ring.get(i);
            final float[] p2 = ring.get((i + 1) % n);
            final float dx = p2[0] - p1[0], dy = p2[1] - p1[1];
            final float len = (float) Math.sqrt(dx * dx + dy * dy);
            if (len == 0) {
                continue;
            }
            final float[] normal = {dy / len, -dx / len, 0};
            pieces.add(new Piece(new float[][]{
                    {p1[0], p1[1], HALF_DEPTH},
                    {p2[0], p2[1], HALF_DEPTH},
                    {p2[0], p2[1], -HALF_DEPTH},
                    {p1[0], p1[1], -HALF_DEPTH}
            }, normal, side, false));
        }

        // Самолётик на обеих гранях, приподнятый над поверхностью.
        addPlane(HALF_DEPTH + 0.004f, new float[]{0, 0, 1}, false);
        addPlane(-HALF_DEPTH - 0.004f, new float[]{0, 0, -1}, true);
    }

    /**
     * Пропорции самолёта — от плоской иконки, а вот подъём другой.
     *
     * На плоском знаке центр самолёта поднят на три процента: вся его масса
     * внизу, в развале крыльев, и посаженный по геометрическому центру он
     * выглядит съехавшим. В объёме тот же подъём читается как «слишком
     * высоко» — так и сказал владелец. Здесь самолёт сидит ниже
     * геометрического центра.
     *
     * Размер тоже другой. На плоском знаке самолёт занимает половину поля, а в
     * объёме плашка не упирается в края кадра, и тот же самолёт внутри неё
     * читается мельче. Поэтому он увеличен почти на треть — чтобы в кадре
     * выглядеть так же, как на иконке. Варианты размера и подъёма отрисованы
     * рядом с плоским знаком (tools/plane3d_check.py) и выбраны глазами.
     */
    /** Половины нового знака (tools/plane_glyph.py --java): x вправо, y вверх, центр в нуле. */
    private static final float[] GLYPH_LEFT = {0.0000f, -0.3207f, 0.0000f, -0.3207f, -0.4996f, -0.4953f, -0.5055f, -0.4974f, -0.5113f, -0.4988f, -0.5170f, -0.4997f, -0.5225f, -0.5000f, -0.5279f, -0.4997f, -0.5332f, -0.4988f, -0.5384f, -0.4975f, -0.5432f, -0.4960f, -0.5478f, -0.4941f, -0.5522f, -0.4920f, -0.5562f, -0.4896f, -0.5600f, -0.4870f, -0.5635f, -0.4841f, -0.5666f, -0.4810f, -0.5694f, -0.4777f, -0.5718f, -0.4741f, -0.5739f, -0.4703f, -0.5756f, -0.4663f, -0.5767f, -0.4621f, -0.5771f, -0.4579f, -0.5767f, -0.4536f, -0.5756f, -0.4493f, -0.5737f, -0.4449f, -0.5710f, -0.4404f, -0.0494f, 0.4747f, -0.0470f, 0.4787f, -0.0441f, 0.4824f, -0.0409f, 0.4857f, -0.0373f, 0.4887f, -0.0332f, 0.4914f, -0.0287f, 0.4937f, -0.0240f, 0.4956f, -0.0193f, 0.4972f, -0.0145f, 0.4984f, -0.0097f, 0.4993f, -0.0049f, 0.4998f, 0.0000f, 0.5000f};
    private static final float[] GLYPH_RIGHT = {0.0000f, 0.5000f, 0.0048f, 0.4998f, 0.0097f, 0.4993f, 0.0145f, 0.4984f, 0.0192f, 0.4972f, 0.0240f, 0.4956f, 0.0287f, 0.4937f, 0.0332f, 0.4914f, 0.0372f, 0.4887f, 0.0409f, 0.4857f, 0.0441f, 0.4824f, 0.0470f, 0.4787f, 0.0494f, 0.4747f, 0.5710f, -0.4404f, 0.5737f, -0.4449f, 0.5756f, -0.4493f, 0.5767f, -0.4536f, 0.5771f, -0.4579f, 0.5767f, -0.4621f, 0.5756f, -0.4663f, 0.5739f, -0.4703f, 0.5718f, -0.4741f, 0.5694f, -0.4777f, 0.5666f, -0.4810f, 0.5635f, -0.4841f, 0.5600f, -0.4870f, 0.5562f, -0.4896f, 0.5522f, -0.4920f, 0.5478f, -0.4941f, 0.5432f, -0.4960f, 0.5384f, -0.4975f, 0.5333f, -0.4988f, 0.5279f, -0.4997f, 0.5225f, -0.5000f, 0.5170f, -0.4997f, 0.5113f, -0.4988f, 0.5055f, -0.4974f, 0.4996f, -0.4953f, 0.0000f, -0.3207f};

    private void addPlane(float z, float[] normal, boolean mirror) {
        // Знак с 2026-11-13: скруглённый самолётик ровно по центру плашки.
        // Две половины разной светлоты, как сгиб бумаги.
        final float k = mirror ? -1f : 1f;
        pieces.add(new Piece(half(GLYPH_LEFT, z, k), normal, mirror ? WING_RIGHT : WING_LEFT, true));
        pieces.add(new Piece(half(GLYPH_RIGHT, z, k), normal, mirror ? WING_LEFT : WING_RIGHT, true));
    }

    private static float[][] half(float[] flat, float z, float k) {
        final float[][] out = new float[flat.length / 2][];
        for (int i = 0; i < out.length; i++) {
            out[i] = new float[]{flat[i * 2] * k, flat[i * 2 + 1], z};
        }
        return out;
    }

    // ------------------------------------------------------------------ рисунок

    private static float[] normalize(float x, float y, float z) {
        final float len = (float) Math.sqrt(x * x + y * y + z * z);
        return new float[]{x / len, y / len, z / len};
    }

    private final float[] tmp = new float[3];

    /** Поворот вокруг вертикали, затем небольшой наклон к зрителю. */
    private void rotate(float x, float y, float z, float sinA, float cosA,
                        float sinT, float cosT, float[] out) {
        final float rx = x * cosA + z * sinA;
        final float rz = -x * sinA + z * cosA;
        out[0] = rx;
        out[1] = y * cosT - rz * sinT;
        out[2] = y * sinT + rz * cosT;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final long now = System.currentTimeMillis();
        if (lastFrame != 0 && spinning) {
            angle += (now - lastFrame) * 0.04f;
        }
        lastFrame = now;
        if (angle > 360f) {
            angle -= 360f;
        }

        final int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) {
            return;
        }
        final float cx = w / 2f, cy = h / 2f;
        // Запас на перспективу. Предыдущее значение я взял на глаз, и при
        // развороте верхний угол вылезал за кадр — владелец это увидел.
        // Теперь оно посчитано: максимум проекции по всем углам поворота
        // приходится на вертикаль и равен 0,412 от расстояния до камеры,
        // значит множитель должен быть не больше 0,357. Взято 0,34 — знак
        // занимает 95 процентов высоты кадра и не касается краёв.
        final float focal = CAM_Z * Math.min(w, h) * 0.34f;

        final double a = Math.toRadians(angle), t = Math.toRadians(TILT);
        final float sinA = (float) Math.sin(a), cosA = (float) Math.cos(a);
        final float sinT = (float) Math.sin(t), cosT = (float) Math.cos(t);

        // Два прохода: сначала тело, потом наклейки. Порядка внутри прохода
        // не нужно — видимые грани выпуклой фигуры не перекрываются.
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < pieces.size(); i++) {
                final Piece piece = pieces.get(i);
                if (piece.decal != (pass == 1)) {
                    continue;
                }
                rotate(piece.normal[0], piece.normal[1], piece.normal[2],
                        sinA, cosA, sinT, cosT, tmp);
                final float nx = tmp[0], ny = tmp[1], nz = tmp[2];

                float toCamera = 0f;
                path.reset();
                for (int j = 0; j < piece.points.length; j++) {
                    final float[] p = piece.points[j];
                    rotate(p[0], p[1], p[2], sinA, cosA, sinT, cosT, tmp);
                    toCamera += nx * -tmp[0] + ny * -tmp[1] + nz * (CAM_Z - tmp[2]);
                    final float denom = Math.max(CAM_Z - tmp[2], 0.1f);
                    final float sx = cx + tmp[0] * focal / denom;
                    final float sy = cy - tmp[1] * focal / denom;
                    if (j == 0) {
                        path.moveTo(sx, sy);
                    } else {
                        path.lineTo(sx, sy);
                    }
                }
                if (toCamera <= 0) {
                    continue;   // грань отвёрнута от зрителя
                }
                path.close();
                paint.setColor(shade(piece.color, nx, ny, nz));
                canvas.drawPath(path, paint);
            }
        }

        postInvalidateOnAnimation();
    }

    /** Свет сверху-спереди плюс мягкая подсветка снизу: изнанка не чернеет. */
    private static int shade(int color, float nx, float ny, float nz) {
        final float top = Math.max(nx * LIGHT[0] + ny * LIGHT[1] + nz * LIGHT[2], 0f);
        final float fill = Math.max(-(nx * LIGHT[0] + ny * LIGHT[1] + nz * LIGHT[2]), 0f);
        final float light = 0.62f + 0.38f * top + 0.12f * fill;
        return Color.argb(Color.alpha(color),
                clamp(Color.red(color) * light),
                clamp(Color.green(color) * light),
                clamp(Color.blue(color) * light));
    }

    /** Тот же цвет на восьмую часть темнее — для рёбер. */
    private static int darker(int color) {
        return Color.argb(Color.alpha(color),
                clamp(Color.red(color) * 0.877f),
                clamp(Color.green(color) * 0.877f),
                clamp(Color.blue(color) * 0.877f));
    }

    private static int clamp(float value) {
        return value < 0 ? 0 : (value > 255 ? 255 : (int) value);
    }
}
