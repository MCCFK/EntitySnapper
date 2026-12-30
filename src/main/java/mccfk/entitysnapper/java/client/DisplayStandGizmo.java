package mccfk.entitysnapper.java.client;

import java.util.function.Consumer;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mccfk.entitysnapper.java.client.DisplayStandSettingsOverlay.GizmoMode;
import mccfk.entitysnapper.java.display.DisplayConfig;

public class DisplayStandGizmo {

    private static final float BASE_TOP_Y = 2.0f / 16.0f;
    private static final float ARM_LEN = 0.65f;
    private static final float HANDLE_DIST = 0.55f;
    private static final float RING_RADIUS = 0.62f;
    private static final float LINE_WIDTH = 0.012f;
    private static final float HANDLE_SIZE = 0.055f;
    private static final int HIT_RADIUS = 16;
    private static final int RING_SEGMENTS = 32;

    private static final int COLOR_X = 0xFFF04A4A;
    private static final int COLOR_Y = 0xFF4AF04A;
    private static final int COLOR_Z = 0xFF4A84F0;
    private static final int[] COLORS = { COLOR_X, COLOR_Y, COLOR_Z };

    private Matrix4f camera;
    private GizmoMode activeMode = GizmoMode.NONE;
    private int activeAxis = -1;
    private int activeSign = 1;
    private double lastMouseX;
    private double lastMouseY;

    public void setCamera(Matrix4f camera) {
        this.camera = camera;
    }

    public void render(GuiGraphics graphics, GizmoMode mode, DisplayConfig config) {
        if (camera == null || mode == GizmoMode.NONE) {
            return;
        }
        Vector3f origin = origin(config);
        VertexConsumer buffer = graphics.bufferSource().getBuffer(RenderType.guiOverlay());
        if (mode == GizmoMode.TRANSLATE) {
            for (int axis = 0; axis < 3; axis++) {
                Vector3f dir = axisVector(axis);
                Vector3f start = add(origin, dir, -ARM_LEN * 0.6f);
                Vector3f end = add(origin, dir, ARM_LEN);
                addThickLine(buffer, camera, start, end, LINE_WIDTH * 1.3f, COLORS[axis]);
                addArrowHead(buffer, camera, end, dir, COLORS[axis]);
            }
            addBoxHandle(buffer, camera, origin, HANDLE_SIZE * 0.8f, 0xFFE8E8E8);
        } else if (mode == GizmoMode.SCALE) {
            for (int axis = 0; axis < 3; axis++) {
                Vector3f dir = axisVector(axis);
                Vector3f start = add(origin, dir, -HANDLE_DIST);
                Vector3f end = add(origin, dir, HANDLE_DIST);
                addThickLine(buffer, camera, start, end, LINE_WIDTH, COLORS[axis]);
                addBoxHandle(buffer, camera, end, HANDLE_SIZE, COLORS[axis]);
                addBoxHandle(buffer, camera, start, HANDLE_SIZE, COLORS[axis]);
            }
            addRing(buffer, camera, origin, 2, HANDLE_SIZE * 1.5f, LINE_WIDTH, 0xFFE8E8E8, 16);
        } else if (mode == GizmoMode.ROTATE) {
            for (int axis = 0; axis < 3; axis++) {
                addRing(buffer, camera, origin, axis, RING_RADIUS, LINE_WIDTH * 1.15f,
                        COLORS[axis], RING_SEGMENTS);
                Vector3f handle = rotateHandle(origin, axis);
                addBoxHandle(buffer, camera, handle, HANDLE_SIZE * 0.8f, COLORS[axis]);
            }
        }
        graphics.bufferSource().endBatch();
    }

    public boolean beginDrag(double mouseX, double mouseY, GizmoMode mode, DisplayConfig config) {
        if (camera == null || mode == GizmoMode.NONE) {
            return false;
        }
        double best = HIT_RADIUS;
        int bestAxis = -1;
        int bestSign = 1;
        Vector3f origin = origin(config);
        for (int axis = 0; axis < 3; axis++) {
            Vector3f dir = axisVector(axis);
            if (mode == GizmoMode.ROTATE) {
                Vector2D screen = project(rotateHandle(origin, axis));
                double dist = Math.hypot(screen.x() - mouseX, screen.y() - mouseY);
                if (dist < best) {
                    best = dist;
                    bestAxis = axis;
                    bestSign = 1;
                }
            } else {
                float dist3 = mode == GizmoMode.TRANSLATE ? ARM_LEN : HANDLE_DIST;
                for (int sign : new int[] { 1, -1 }) {
                    Vector2D screen = project(add(origin, dir, dist3 * sign));
                    double dist = Math.hypot(screen.x() - mouseX, screen.y() - mouseY);
                    if (dist < best) {
                        best = dist;
                        bestAxis = axis;
                        bestSign = sign;
                    }
                }
            }
        }
        if (bestAxis < 0) {
            return false;
        }
        this.activeMode = mode;
        this.activeAxis = bestAxis;
        this.activeSign = bestSign;
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        return true;
    }

    public boolean drag(double mouseX, double mouseY, DisplayConfig config, Consumer<DisplayConfig> updater) {
        if (activeMode == GizmoMode.NONE || activeAxis < 0 || camera == null) {
            return false;
        }
        double dx = mouseX - lastMouseX;
        double dy = mouseY - lastMouseY;
        lastMouseX = mouseX;
        lastMouseY = mouseY;

        Vector3f origin = origin(config);
        Vector2D dirScreen;
        double unitsPerStep;
        if (activeMode == GizmoMode.ROTATE) {
            Vector3f handle = rotateHandle(origin, activeAxis);
            Vector3f tangent = rotateTangent(activeAxis);
            Vector2D a = project(handle);
            Vector2D b = project(add(handle, tangent, 0.25f));
            dirScreen = new Vector2D(b.x() - a.x(), b.y() - a.y());
            unitsPerStep = 180.0;
        } else {
            Vector3f axisVec = axisVector(activeAxis);
            Vector2D a = project(origin);
            Vector2D b = project(add(origin, axisVec, 1.0f));
            dirScreen = new Vector2D(b.x() - a.x(), b.y() - a.y());
            unitsPerStep = 1.0;
        }
        double lenSq = dirScreen.x() * dirScreen.x() + dirScreen.y() * dirScreen.y();
        if (lenSq < 1e-6) {
            return true;
        }
        double delta = (dx * dirScreen.x() + dy * dirScreen.y()) / lenSq * unitsPerStep * activeSign;
        updater.accept(applyDelta(config, activeMode, activeAxis, delta));
        return true;
    }

    public void endDrag() {
        this.activeMode = GizmoMode.NONE;
        this.activeAxis = -1;
    }

    public boolean dragging() {
        return activeMode != GizmoMode.NONE;
    }

    private static DisplayConfig applyDelta(DisplayConfig config, GizmoMode mode, int axis, double delta) {
        double ox = config.offsetX();
        double oy = config.offsetY();
        double oz = config.offsetZ();
        double sx = config.scaleX();
        double sy = config.scaleY();
        double sz = config.scaleZ();
        double rx = config.rotX();
        double ry = config.rotY();
        double rz = config.rotZ();
        if (mode == GizmoMode.TRANSLATE) {
            if (axis == 0) ox = clamp(ox + delta, -1.0, 1.0);
            else if (axis == 1) oy = clamp(oy + delta, -1.0, 1.0);
            else oz = clamp(oz + delta, -1.0, 1.0);
        } else if (mode == GizmoMode.SCALE) {
            if (axis == 0) sx = clamp(sx + delta, 0.0, 2.0);
            else if (axis == 1) sy = clamp(sy + delta, 0.0, 2.0);
            else sz = clamp(sz + delta, 0.0, 2.0);
        } else {
            if (axis == 0) rx = clamp(rx + delta, -360.0, 360.0);
            else if (axis == 1) ry = clamp(ry + delta, -360.0, 360.0);
            else rz = clamp(rz + delta, -360.0, 360.0);
        }
        return new DisplayConfig(ox, oy, oz, sx, sy, sz, rx, ry, rz, config.lightLevel());
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private Vector2D project(Vector3f point) {
        Vector3f transformed = camera.transformPosition(point, new Vector3f());
        return new Vector2D(transformed.x, transformed.y);
    }

    private static Vector3f origin(DisplayConfig config) {
        return new Vector3f(
                0.5f + (float) config.offsetX(),
                BASE_TOP_Y + (float) config.offsetY(),
                0.5f + (float) config.offsetZ());
    }

    private static Vector3f axisVector(int axis) {
        return axis == 0 ? new Vector3f(1, 0, 0)
                : axis == 1 ? new Vector3f(0, 1, 0) : new Vector3f(0, 0, 1);
    }

    private static Vector3f rotateHandle(Vector3f origin, int axis) {
        return axis == 0 ? add(origin, new Vector3f(0, 1, 0), RING_RADIUS)
                : axis == 1 ? add(origin, new Vector3f(0, 0, 1), RING_RADIUS)
                : add(origin, new Vector3f(1, 0, 0), RING_RADIUS);
    }

    private static Vector3f rotateTangent(int axis) {
        return axis == 0 ? new Vector3f(0, 0, 1)
                : axis == 1 ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
    }

    private static Vector3f add(Vector3f base, Vector3f dir, float length) {
        return new Vector3f(base.x + dir.x * length, base.y + dir.y * length, base.z + dir.z * length);
    }

    private static void addQuad(VertexConsumer buffer, Matrix4f camera,
            Vector3f a, Vector3f b, Vector3f c, Vector3f d, int color) {
        buffer.addVertex(camera, a.x, a.y, a.z).setColor(color);
        buffer.addVertex(camera, b.x, b.y, b.z).setColor(color);
        buffer.addVertex(camera, c.x, c.y, c.z).setColor(color);
        buffer.addVertex(camera, d.x, d.y, d.z).setColor(color);
    }

    private static void addThickLine(VertexConsumer buffer, Matrix4f camera,
            Vector3f from, Vector3f to, float width, int color) {
        Vector3f dir = new Vector3f(to).sub(from).normalize();
        Vector3f ref = Math.abs(dir.y) < 0.9f ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0);
        Vector3f u = new Vector3f(dir).cross(ref).normalize().mul(width);
        Vector3f v = new Vector3f(dir).cross(u).normalize().mul(width);
        addQuad(buffer, camera,
                new Vector3f(from).sub(u), new Vector3f(from).add(u),
                new Vector3f(to).add(u), new Vector3f(to).sub(u), color);
        addQuad(buffer, camera,
                new Vector3f(from).sub(v), new Vector3f(from).add(v),
                new Vector3f(to).add(v), new Vector3f(to).sub(v), color);
    }

    private static void addArrowHead(VertexConsumer buffer, Matrix4f camera,
            Vector3f tip, Vector3f dir, int color) {
        Vector3f base = add(tip, dir, -0.12f);
        Vector3f ref = Math.abs(dir.y) < 0.9f ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0);
        Vector3f u = new Vector3f(dir).cross(ref).normalize().mul(0.055f);
        Vector3f v = new Vector3f(dir).cross(u).normalize().mul(0.055f);
        addQuad(buffer, camera, base.sub(u), tip, base.add(u), tip, color);
        addQuad(buffer, camera, base.sub(v), tip, base.add(v), tip, color);
    }

    private static void addBoxHandle(VertexConsumer buffer, Matrix4f camera,
            Vector3f center, float size, int color) {
        float h = size;
        Vector3f x0 = new Vector3f(center.x - h, center.y - h, center.z - h);
        Vector3f x1 = new Vector3f(center.x + h, center.y - h, center.z - h);
        Vector3f x2 = new Vector3f(center.x + h, center.y + h, center.z - h);
        Vector3f x3 = new Vector3f(center.x - h, center.y + h, center.z - h);
        Vector3f x4 = new Vector3f(center.x - h, center.y - h, center.z + h);
        Vector3f x5 = new Vector3f(center.x + h, center.y - h, center.z + h);
        Vector3f x6 = new Vector3f(center.x + h, center.y + h, center.z + h);
        Vector3f x7 = new Vector3f(center.x - h, center.y + h, center.z + h);
        addQuad(buffer, camera, x0, x3, x2, x1, color);
        addQuad(buffer, camera, x4, x5, x6, x7, color);
        addQuad(buffer, camera, x0, x1, x5, x4, color);
        addQuad(buffer, camera, x2, x3, x7, x6, color);
        addQuad(buffer, camera, x1, x2, x6, x5, color);
        addQuad(buffer, camera, x3, x0, x4, x7, color);
    }

    private static void addRing(VertexConsumer buffer, Matrix4f camera, Vector3f center, int axis,
            float radius, float width, int color, int segments) {
        for (int i = 0; i < segments; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segments);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segments);
            addThickLine(buffer, camera, ringPoint(center, axis, radius, a0),
                    ringPoint(center, axis, radius, a1), width, color);
        }
    }

    private static Vector3f ringPoint(Vector3f center, int axis, float radius, float angle) {
        float c = (float) Math.cos(angle) * radius;
        float s = (float) Math.sin(angle) * radius;
        return axis == 0 ? new Vector3f(center.x, center.y + c, center.z + s)
                : axis == 1 ? new Vector3f(center.x + c, center.y, center.z + s)
                : new Vector3f(center.x + c, center.y + s, center.z);
    }

    private record Vector2D(double x, double y) {
    }
}
