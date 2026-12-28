/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext
 *  net.minecraft.client.render.OverlayTexture
 *  net.minecraft.client.render.RenderLayer
 *  net.minecraft.client.render.VertexConsumer
 *  net.minecraft.entity.Entity
 *  net.minecraft.entity.LivingEntity
 *  net.minecraft.util.Identifier
 *  net.minecraft.util.math.Direction
 *  net.minecraft.util.math.Vec3d
 *  net.minecraft.util.math.Vec3i
 *  org.joml.Matrix4f
 */
package garden;

import garden.Garden;
import garden.GardenClient;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class Mesh {
    final VertexConsumer out;
    final Matrix4f matrix;
    final Vec3d cam;
    final float dt;
    final double time;
    static final int INK = 2431038;
    static final int BARK = 4599900;
    static final int LEAF = 8540845;
    static final int EDGE = 13994239;
    static final int SUN = 16765559;
    static final int HEART = 7667692;
    static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);
    static final Vec3d X = new Vec3d(1.0, 0.0, 0.0);
    final boolean matte;
    int illumination=0xf000f0;
    final Vec3d Z = new Vec3d(0.0, 0.0, 1.0);

    Mesh(WorldRenderContext c, boolean matte) {
        this.matte = matte;
        this.cam = c.camera().getPos();
        this.matrix = c.matrixStack().peek().getPositionMatrix();
        this.dt = c.tickDelta();
        this.time = (double)((float)(c.world().getTime() % 36000L) + this.dt) * 0.08;
        this.out = c.consumers().getBuffer(matte?RenderLayer.getEntityCutoutNoCull(Garden.id("textures/bloom_atlas.png")):RenderLayer.getEntityTranslucent(Garden.id("textures/grain.png")));
    }

    private final java.util.List<Guardian.Halo> pollen = new java.util.ArrayList<>();
    private boolean golden;
    private void glowAt(Vec3d p, double radius) {
        if (anchor != null) p = anchor.add(p.subtract(anchor).multiply(scale));
        Vec3d eye = cam.subtract(p);
        if (eye.lengthSquared() < 32*32)
            pollen.add(new Guardian.Halo(p.add(eye.normalize().multiply(radius*.32)), radius, 0xffcb38, 126));
    }
    Vec3d anchor;
    double scale = 1.0;

    void beginScale(Vec3d around, double factor) {
        this.anchor = around;
        this.scale = factor;
    }

    void endScale() {
        this.anchor = null;
        this.scale = 1.0;
    }

    void point(Vec3d v, int tile, double u, double w, int shade) {
        if (this.scale != 1.0 && this.anchor != null) {
            v = this.anchor.add(v.subtract(this.anchor).multiply(this.scale));
        }
        float tx = (float)((double)(tile % 4 * 16) + 0.05 + (double)u * 15.9) / 64.0f;
        float ty = (float)((double)(tile / 4 * 16) + 0.05 + (double)w * 15.9) / 64.0f;
        int red = shade;
        int green = shade;
        int blue = shade;
        if (this.matte) {
            int color=golden ? 0xffe536 : 0xaaa1bd;
            if (golden) {
                tx = (48.5f + (float)u * 15f) / 64f;
                ty = (.5f + (float)w * 15f) / 64f;
            }
            double value = 0.54 + 0.46 * (double)shade / 255.0;
            red = (int)((double)(color >> 16) * value);
            green = (int)((double)(color >> 8 & 0xFF) * value);
            blue = (int)((double)(color & 0xFF) * value);
        }
        if(!matte){
            int rgb=palette[tile&15];
            red=(rgb>>16&255)*shade/255;green=(rgb>>8&255)*shade/255;blue=(rgb&255)*shade/255;
        }
        this.out.vertex(this.matrix, (float)(v.x - this.cam.x), (float)(v.y - this.cam.y), (float)(v.z - this.cam.z)).color(red, green, blue, alpha).texture(tx, ty).overlay(OverlayTexture.DEFAULT_UV).light(golden ? 0xf000f0 : illumination).normal(0.0f, 1.0f, 0.0f).next();
    }

    void face(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int tile, int shade) {
        this.point(a, tile, 0, 0, shade);
        this.point(b, tile, 1, 0, shade);
        this.point(c, tile, 1, 1, shade);
        this.point(d, tile, 0, 1, shade);
    }

    void box(Vec3d p, Vec3d r, Vec3d u, Vec3d f, double width, double height, double depth, int tile) {
        Vec3d x = r.multiply(width * 0.5);
        Vec3d y = u.multiply(height * 0.5);
        Vec3d z = f.multiply(depth * 0.5);
        Vec3d a = p.subtract(x).add(y).add(z);
        Vec3d b = p.add(x).add(y).add(z);
        Vec3d c = p.add(x).subtract(y).add(z);
        Vec3d d = p.subtract(x).subtract(y).add(z);
        Vec3d e = p.subtract(x).add(y).subtract(z);
        Vec3d g = p.add(x).add(y).subtract(z);
        Vec3d h = p.add(x).subtract(y).subtract(z);
        Vec3d j = p.subtract(x).subtract(y).subtract(z);
        this.face(a, b, c, d, tile, 240);
        this.face(g, e, j, h, tile, 229);
        this.face(e, a, d, j, tile, 192);
        this.face(b, g, h, c, tile, 211);
        this.face(e, g, b, a, tile, 255);
        this.face(d, c, h, j, tile, 140);
    }

    void cube(Vec3d p, double w, double h, double d, int tile) {
        this.box(p, X, UP, this.Z, w, h, d, tile);
    }

    void rod(Vec3d a, Vec3d b, double w, double d, int tile) {
        Vec3d u = b.subtract(a).normalize();
        Vec3d r = u.crossProduct(Math.abs(u.y) > 0.96 ? this.Z : UP).normalize();
        this.box(a.lerp(b, 0.5), r, u, r.crossProduct(u), w, b.distanceTo(a) + w * 0.22, d, tile);
    }

    Vec3d radial(double a) {
        return new Vec3d(Math.cos(a), 0.0, Math.sin(a));
    }

    Vec3d center(int id) {
        Entity e = GardenClient.mc().world.getEntityById(id);
        return e == null ? null : e.getLerpedPos(this.dt).add(0.0, (double)e.getHeight() * 0.55, 0.0);
    }

    void petals(Vec3d p, double size, int shade, int count, double spread) {
        for (int i = 0; i < count; ++i) {
            Vec3d r = this.radial(Math.PI * 2 * (double)i / (double)count);
            Vec3d t = r.crossProduct(UP);
            Vec3d tip = p.add(r.multiply(size * 0.68)).add(0.0, size * (0.22 + spread), 0.0);
            this.rod(p, tip, 0.45 * size, 0.19 * size, shade);
            this.box(tip, t, UP, r, 0.37 * size, 0.34 * size, 0.25 * size, shade);
            this.box(tip.add(0.0, size * 0.22, 0.0), t, UP, r, 0.19 * size, 0.16 * size, 0.21 * size, shade == 7 ? 7 : 4);
        }
        this.cube(p.add(0.0, 0.29 * size, 0.0), size * 0.51, size * 0.62, size * 0.51, shade == 7 ? 7 : 6);
        this.cube(p.add(0.0, 0.64 * size, 0.0), size * 0.24, size * 0.18, size * 0.24, shade == 7 ? 7 : 5);
    }

    void band(Vec3d[] path, double[] widths, double[] depths, Vec3d side, int tile) {
        Vec3d[] before = null;
        for (int i = 0; i < path.length; ++i) {
            int k;
            Vec3d p = path[i];
            Vec3d axis = path[Math.min(path.length - 1, i + 1)].subtract(path[Math.max(0, i - 1)]).normalize();
            Vec3d back = axis.crossProduct(side).normalize();
            Vec3d right = back.crossProduct(axis).normalize();
            Vec3d[] now = new Vec3d[8];
            for (k = 0; k < 8; ++k) {
                double a = ((double)k + 0.5) * Math.PI / 4.0;
                now[k] = p.add(right.multiply(Math.cos(a) * widths[i])).add(back.multiply(Math.sin(a) * depths[i]));
            }
            if (before != null) {
                for (k = 0; k < 8; ++k) {
                    int j = (k + 1) % 8;
                    int shade=184+(int)(60*Math.cos(k*Math.PI/4));
                    double s0=k/8d,s1=(k+1)/8d,t0=(i-1d)/(path.length-1),t1=(double)i/(path.length-1);
                    point(before[k],tile,s0,t0,shade);point(before[j],tile,s1,t0,shade);
                    point(now[j],tile,s1,t1,shade);point(now[k],tile,s0,t1,shade);
                }
            }
            before = now;
        }
    }

    void blade(Vec3d base, Vec3d out, Vec3d up, double len, double rise, double width, int tile) {
        Vec3d end = base.add(out.multiply(len)).add(up.multiply(rise));
        Vec3d[] path = new Vec3d[]{base, base.lerp(end, 0.36).add(up.multiply(0.045)), base.lerp(end, 0.73).add(up.multiply(-0.015)), end};
        this.band(path, new double[]{width * 0.42, width, width * 0.67, 0.008}, new double[]{0.045, 0.073, 0.042, 0.006}, out.crossProduct(up), tile);
    }

    void bulb(Vec3d a, Vec3d up, Vec3d target, boolean active) {
        Vec3d r;
        int i;
        Vec3d x = Math.abs(up.y) > 0.9 ? X : UP;
        Vec3d z = x.crossProduct(up).normalize();
        Vec3d base = a.subtract(up.multiply(0.094));
        for (int i2 = 0; i2 < 5; ++i2) {
            double angle = Math.PI * 2 * (double)i2 / 5.0 + 0.28;
            Vec3d r2 = x.multiply(Math.cos(angle)).add(z.multiply(Math.sin(angle)));
            Vec3d t = r2.crossProduct(up);
            Vec3d last = base;
            for (int j = 1; j <= 6; ++j) {
                Vec3d point = base.add(r2.multiply((0.177 + 0.014 * Math.cos(i2 * 4)) * (double)j)).add(t.multiply(0.13 * Math.sin((double)j * 1.17 + (double)(i2 * 2)))).add(up.multiply(0.015 + 0.036 * (double)Math.max(0, 3 - j)));
                this.rod(last, point, 0.135 - 0.019 * (double)j, 0.105 - 0.015 * (double)j, 1);
                if (j == 4 || j == 5) {
                    Vec3d fork = point.add(r2.multiply(0.15)).add(t.multiply(j == 4 ? 0.16 : -0.16));
                    this.rod(point, fork, 0.034, 0.036, 1);
                    this.rod(fork, fork.add(r2.multiply(0.16)).add(up.multiply(0.06)), 0.018, 0.02, 13);
                }
                last = point;
            }
        }
        if (!active) {
            this.box(a, x, up, z, 0.39, 0.2, 0.39, 7);
            return;
        }
        Vec3d crown = a.add(up.multiply(0.55));
        Vec3d dir = target == null ? up : target.subtract(crown).normalize();
        this.box(a.add(up.multiply(0.16)), x, up, z, 0.42, 0.45, 0.42, 0);
        this.box(a.add(up.multiply(0.36)), x, up, z, 0.32, 0.22, 0.32, 13);
        Vec3d heart = crown.add(up.multiply(.075)).add(dir.multiply(.045));
        golden = true;
        this.box(heart, x, up, z, .181, .164, .181, 3);
        golden = false;
        glowAt(heart, .27);
        for (i = 0; i < 6; ++i) {
            double angle = (double)i * Math.PI / 3.0;
            r = x.multiply(Math.cos(angle)).add(z.multiply(Math.sin(angle)));
            Vec3d t = r.crossProduct(up);
            double open = (target == null ? 0.01 : 0.13) + 0.028 * Math.sin(this.time * 1.8 + (double)i);
            Vec3d[] path = new Vec3d[]{a.add(r.multiply(0.14)), a.add(r.multiply(0.334)).add(up.multiply(0.12)), a.add(r.multiply(0.39 + open)).add(up.multiply(0.35)), a.add(r.multiply(0.28 + open)).add(up.multiply(0.56)), a.add(r.multiply(0.065 + open)).add(up.multiply(0.59))};
            this.band(path, new double[]{0.09, 0.177, 0.153, 0.102, 0.016}, new double[]{0.064, 0.098, 0.067, 0.048, 0.009}, t, i % 2 == 0 ? 1 : 0);
            this.blade(a, r, up, 0.49, 0.07, 0.16, 1);
        }
        for (i = 0; i < 4; ++i) {
            double angle = 1.5707963267948966 * (double)i + 0.4;
            r = x.multiply(Math.cos(angle)).add(z.multiply(Math.sin(angle)));
            Vec3d t = r.crossProduct(up);
            double open = target == null ? 0.0 : 0.24;
            Vec3d[] loop = new Vec3d[]{a.add(r.multiply(0.29)), a.add(r.multiply(0.51)).add(up.multiply(0.32)), a.add(r.multiply(0.55 + open)).add(up.multiply(0.68)), a.add(r.multiply(0.43 + open)).add(up.multiply(0.86)), a.add(r.multiply(0.21 + open)).add(up.multiply(0.79)), a.add(r.multiply(0.016 + open)).add(up.multiply(0.601))};
            this.band(loop, new double[]{0.08, 0.085, 0.064, 0.045, 0.032, 0.006}, new double[]{0.06, 0.072, 0.054, 0.04, 0.021, 0.005}, t, 1);
        }
    }

    // One continuous texture along the curved stalk, with a circular section at every sample.
    void stem(Vec3d[] path,double[] radius,Vec3d side){
        int steps=cam.squaredDistanceTo(path[0])<324?3:1;
        int n=(path.length-1)*steps;
        Vec3d[] prev=null;
        for(int i=0;i<=n;i++){
            int index=Math.min(path.length-2,i/steps);
            double u=(double)i/steps-index;
            Vec3d a=path[index],b=path[index+1];
            Vec3d v1=b.subtract(path[Math.max(0,index-1)]).multiply(.5);
            Vec3d v2=path[Math.min(path.length-1,index+2)].subtract(a).multiply(.5);
            double h=u*u*(3-2*u);
            Vec3d center=a.lerp(b,h).add(v1.multiply(u*(1-u)*(1-u))).subtract(v2.multiply(u*u*(1-u)));
            Vec3d axis=b.subtract(a).multiply(6*u*(1-u)).add(v1.multiply(1-4*u+3*u*u)).add(v2.multiply(3*u*u-2*u)).normalize();
            Vec3d normal=axis.crossProduct(side).normalize();
            double width=radius[index]+(radius[index+1]-radius[index])*u;
            Vec3d[] ring=new Vec3d[12];
            for(int j=0;j<12;j++){
                double angle=j*Math.PI/6;
                ring[j]=center.add(side.multiply(width*Math.cos(angle))).add(normal.multiply(width*Math.sin(angle)));
            }
            if(prev!=null)for(int j=0;j<12;j++){
                int k=(j+1)%12;
                int light=(int)(169+68*Math.cos(j*Math.PI/6+.8));
                double u0=j/12d,u1=(j+1)/12d,v0=(i-1d)/n,v=(double)i/n;
                point(prev[j],2,u0,v0,light);point(prev[k],2,u1,v0,light);
                point(ring[k],2,u1,v,light);point(ring[j],2,u0,v,light);
            }
            prev=ring;
        }
    }

    void flower(GardenClient.Flower plant) {
        Vec3d r;
        int j;
        Vec3d facing;
        Vec3d a = plant.pos();
        if (this.cam.squaredDistanceTo(a) > 4096.0) {
            return;
        }
        Vec3d target = this.center(plant.target());
        if (!plant.vine()) {
            Vec3d up = Vec3d.of((Vec3i)Direction.values()[plant.face()].getVector());
            this.beginScale(a, 0.7);
            this.bulb(a, up, target, plant.bloom() >= 0);
            this.endScale();
            return;
        }
        for (int k = 0; k < 2; ++k) {
            for (int j2 = 0; j2 < 7; ++j2) {
                Vec3d r2 = this.radial((double)(j2 * 2) * Math.PI / 7.0 + (double)k * 0.46);
                this.blade(a.add(0.0, (double)k * 0.068 - 0.055, 0.0), r2, UP, 0.79 - (double)k * 0.18, 0.12 + (double)k * 0.14, 0.31, plant.bloom() < 0 ? 7 : (k == 0 ? 0 : 1));
            }
        }
        if (plant.bloom() < 0) {
            return;
        }
        Vec3d vec3d = facing = target == null ? this.radial(a.z * 0.84 + a.x * 0.41) : target.subtract(a).multiply(1.0, 0.0, 1.0).normalize();
        if (facing.lengthSquared() < 0.1) {
            facing = X;
        }
        Vec3d side = facing.crossProduct(UP);
        double sway = Math.sin(this.time * 0.88 + a.x) * 0.084;
        double reach = (double)plant.reach() / 100.0;
        Vec3d head = a.add(facing.multiply(1.14 + sway)).add(0.0, 2.77 + sway, 0.0);
        Entity victim = GardenClient.mc().world.getEntityById(plant.target());
        double size = 0.54;
        if (victim != null && target != null) {
            head = head.lerp(target.add(0.0, (double)victim.getHeight() * 0.49 + 0.15, 0.0), reach);
            size += reach * Math.max(0.0, (double)victim.getWidth() * 0.58 - 0.22);
        }
        Vec3d elbow = a.subtract(facing.multiply(0.4)).add(0.0, 2.81 + sway, 0.0);
        Vec3d high = elbow.lerp(head, 0.48).add(0.0, 1.12 - 0.43 * reach, 0.0);
        Vec3d[] path = new Vec3d[]{a.add(0.0, -0.055, 0.0), a.add(0.0, 0.29, 0.0), a.subtract(facing.multiply(0.102)).add(0.0, 0.86, 0.0), a.subtract(facing.multiply(0.34)).add(0.0, 1.65, 0.0), a.subtract(facing.multiply(0.47)).add(0.0, 2.36, 0.0), elbow, elbow.lerp(high, 0.36).add(0.0, 0.27, 0.0), elbow.lerp(high, 0.67).add(0.0, 0.16, 0.0), high, high.lerp(head, 0.47).add(0.0, 0.38, 0.0), high.lerp(head, 0.84).add(0.0, 0.424, 0.0), head.add(0.0, 0.39, 0.0), head};
        double[] radius = new double[]{0.37, 0.439, 0.37, 0.277, 0.206, 0.161, 0.13, 0.106, 0.091, 0.077, 0.065, 0.051, 0.041};
        stem(path,radius,side);
        double drop = plant.bound() ? Math.min(1.17, size * 1.32) : 0.53 + reach * 0.11;
        double gap = plant.bound() ? 0.65 : 1.04 + reach * 0.36;
        for (j = 0; j < 8; ++j) {
            r = this.radial((double)j * Math.PI / 4.0 + 0.21);
            Vec3d t = r.crossProduct(UP);
            Vec3d[] petal = new Vec3d[]{head, head.add(r.multiply(size * 0.51)).add(0.0, -0.12, 0.0), head.add(r.multiply(size * 0.91)).add(0.0, -drop * 0.41, 0.0), head.add(r.multiply(size * gap)).add(0.0, -drop * 0.76, 0.0), head.add(r.multiply(size * (plant.bound() ? 0.43 : gap + 0.19))).add(0.0, -drop - (double)(j % 2) * 0.11, 0.0)};
            this.band(petal, new double[]{0.053, size * 0.27, size * 0.405, size * 0.33, 0.018}, new double[]{0.032, 0.063, 0.078, 0.045, 0.012}, t, j % 2 == 0 ? 1 : 0);
            if (j % 2 != 0) continue;
            this.blade(head, r, UP, size * 0.66, -0.32, 0.105, 1);
        }
        if (!plant.bound()) {
            golden = true;
            for (j = 0; j < 5; ++j) {
                r = this.radial((double)(j * 2) * Math.PI / 5.0);
                this.blade(head.add(0.0, -0.08, 0.0), r, UP, 0.235, -0.605, 0.161, 13);
            }
            this.cube(head.add(0.0, -0.49, 0.0), 0.21, 0.26, 0.21, 13);
            golden = false;
            glowAt(head.add(0,-.55,0), .46);
        }
    }

    /** Red translucent hit volume, drawn only while an offensive ability is in its active phase. */
    static void hitboxes(WorldRenderContext c) {
        if (!Config.hitboxes || c.consumers() == null) {
            return;
        }
        Matrix4f m = c.matrixStack().peek().getPositionMatrix();
        Vec3d cam = c.camera().getPos();
        VertexConsumer out = c.consumers().getBuffer(RenderLayer.getDebugFilledBox());
        for (GardenClient.View v : GardenClient.views.values()) {
            if (v.flash <= 0) {
                continue;
            }
            Entity e = c.world().getEntityById(v.id);
            if (e == null || e.isInvisible()) {
                continue;
            }
            double dt = c.tickDelta();
            if (v.action == 0) {
                Vec3d eye = e.getCameraPosVec((float)dt);
                double reach = v.giant ? 4.6 : 3.9;
                double radius = v.giant ? 0.85 : 0.46;
                Mesh.beam(out, m, cam, eye, eye.add(e.getRotationVec((float)dt).multiply(reach)), radius);
            } else if (v.giant && v.action == 1) {
                Vec3d p = e.getLerpedPos((float)dt);
                Mesh.volume(out, m, cam, p.add(-4.8, -0.1, -4.8), p.add(4.8, 0.75, 4.8), 210, 35, 45, 60);
            }
        }
    }

    /** Box aligned with the aim ray: what the server actually sweeps for a strike. */
    private static void beam(VertexConsumer out, Matrix4f m, Vec3d cam, Vec3d a, Vec3d b, double radius) {
        Vec3d d = b.subtract(a);
        double len = d.length();
        if (len < 1.0E-4) {
            return;
        }
        Vec3d dir = d.multiply(1.0 / len);
        MatrixStack ms = new MatrixStack();
        ms.peek().getPositionMatrix().set(m);
        ms.translate(a.x - cam.x, a.y - cam.y, a.z - cam.z);
        ms.multiply(new Quaternionf().rotationTo(new Vector3f(1.0f, 0.0f, 0.0f), new Vector3f((float)dir.x, (float)dir.y, (float)dir.z)));
        WorldRenderer.drawBox(ms, out, 0.0, -radius, -radius, len, radius, radius, 210.0f / 255.0f, 35.0f / 255.0f, 45.0f / 255.0f, 70.0f / 255.0f);
    }

    private static void volume(VertexConsumer out, Matrix4f m, Vec3d cam, Vec3d a, Vec3d b, int r, int g, int bl, int alpha) {
        MatrixStack ms = new MatrixStack();
        ms.peek().getPositionMatrix().set(m);
        ms.translate(-cam.x, -cam.y, -cam.z);
        double x0 = Math.min(a.x, b.x), y0 = Math.min(a.y, b.y), z0 = Math.min(a.z, b.z);
        double x1 = Math.max(a.x, b.x), y1 = Math.max(a.y, b.y), z1 = Math.max(a.z, b.z);
        WorldRenderer.drawBox(ms, out, x0, y0, z0, x1, y1, z1, r / 255.0f, g / 255.0f, bl / 255.0f, alpha / 255.0f);
    }

    int alpha=255;
    static final int[] palette={0x180f2a,0x291948,0x422467,0xa254c8,0xda95ff,0xf5c9ff,0xe6bb69,0x19142b,0x38235c,0x684291,0x993add,0x5722a7,0x25183c,0x5b2781,0xc17bdf,0x100c19};
    void orb(GardenClient.View.Orb shot,double elapsed){
        Vec3d dir=shot.speed().normalize();
        double t=shot.age()+elapsed-1;
        Vec3d p=shot.pos().add(shot.speed().multiply(elapsed-1));
        Vec3d right=dir.crossProduct(Math.abs(dir.y)>.96?X:UP).normalize(),up=right.crossProduct(dir);
        for(int i=0;i<9;i++){
            double a=6.283*i/9+t*.52;
            Vec3d n=right.multiply(Math.cos(a)).add(up.multiply(Math.sin(a)));
            Vec3d rim=p.add(n.multiply(.112+.017*Math.sin(2*a+t)));
            rod(p.add(dir.multiply(.15)),rim,.07,.07,i%2==0?4:10);
            rod(rim,p.subtract(dir.multiply(.28+.1*Math.sin(a*3))),.072,.065,11);
        }
        rod(p,p.add(dir.multiply(.17)),.158,.158,5);
        for(int i=1;i<=9;i++){
            if(t<i*.12)break;
            double a=i*.89-t*.55,w=.094-i*.009;
            cube(p.subtract(dir.multiply(i*.107)).add(right.multiply(.075*Math.cos(a))).add(up.multiply(.075*Math.sin(a))),w,w,w,i<4?4:10);
        }
    }
    // Each fragment samples the surface directly below it. The random offsets stay fixed across frames.
    static void rubble(WorldRenderContext c,GardenClient.View v){
        var client=GardenClient.mc();
        var renderer=client.getBlockRenderManager();
        var ms=c.matrixStack();
        var camera=c.camera().getPos();
        Vec3d across=v.line.crossProduct(UP);
        int i=0;
        for(Vec3d pos:v.trail){
            double distance=pos.squaredDistanceTo(camera);
            double k=Balance.ease((v.rift-v.elapsed(c.tickDelta())-i*.35)/15);
            var rand=new java.util.Random(net.minecraft.util.math.BlockPos.ofFloored(pos).asLong()+i++);
            if(distance>2704||k<.01)continue;
            int count=distance<289?21:distance<900?12:6;
            for(int j=0;j<count;j++){
                double dx=((j%5)+rand.nextDouble())*.31-.775;
                double dz=(((j*8)%21+rand.nextDouble())/21-.5);
                Vec3d at=pos.add(v.line.multiply(dz)).add(across.multiply(dx));
                float spin=rand.nextFloat()*6.28f,lean=(rand.nextFloat()-.5f)*1.12f;
                float size=(float)(k*(.19+rand.nextDouble()*.17)*(1-.32*Math.abs(dx)));
                var b=net.minecraft.util.math.BlockPos.ofFloored(at.add(0,-.01,0));
                if(c.world().getBlockState(b).getCollisionShape(c.world(),b).isEmpty()){
                    for(int h=0;h<Balance.WAVE_STEP;h++){
                        b=b.down();
                        if(!c.world().getBlockState(b).getCollisionShape(c.world(),b).isEmpty())break;
                    }
                }else{
                    for(int h=0;h<Balance.WAVE_STEP;h++){
                        var above=b.up();
                        if(c.world().getBlockState(above).getCollisionShape(c.world(),above).isEmpty())break;
                        b=above;
                    }
                }
                var state=c.world().getBlockState(b);
                var shape=state.getCollisionShape(c.world(),b);
                if(shape.isEmpty()||state.getRenderType()!=net.minecraft.block.BlockRenderType.MODEL)continue;
                double y=b.getY()+shape.getMax(Direction.Axis.Y);
                if(!Balance.step(at.y,y))continue;
                int color=client.getBlockColors().getColor(state,c.world(),b,0);
                int light=WorldRenderer.getLightmapCoordinates(c.world(),b.up());
                ms.push();
                ms.translate(at.x-camera.x,y-camera.y+size*(.35+.32*(1-Math.abs(dx))),at.z-camera.z);
                ms.multiply(new Quaternionf().rotateY(spin).rotateX(lean));
                ms.scale(size,size*1.12f,size);
                ms.translate(-.5,-.5,-.5);
                var buffer=c.consumers().getBuffer(net.minecraft.client.render.RenderLayers.getEntityBlockLayer(state,false));
                renderer.getModelRenderer().render(ms.peek(),buffer,state,renderer.getModel(state),
                    ((color>>16)&255)/255f,((color>>8)&255)/255f,(color&255)/255f,light,OverlayTexture.DEFAULT_UV);
                ms.pop();
            }
        }
    }
    void rite(WorldRenderContext c,RiteClient v){
        Entity e=c.world().getEntityById(v.id);
        if(e==null||e==GardenClient.mc().getCameraEntity()&&!c.camera().isThirdPerson())return;
        Vec3d p=e.getLerpedPos(dt),f=Vec3d.fromPolar(0,e.getYaw(dt)),r=f.crossProduct(UP);
        if(v.used>0){
            Vec3d body=p.add(0,.48+.04*Math.sin(time*5),0);
            box(body,r,UP,f,.19,.2,.29,7);
            rod(body,body.subtract(f.multiply(.34)).add(0,.1,0),.14,.12,13);
            Vec3d face=body.add(f.multiply(.21));
            cube(face,.15,.15,.15,1);rod(face,face.add(f.multiply(.29)).add(0,-.14,0),.021,.02,15);
            for(int s:new int[]{-1,1}){
                Vec3d side=r.multiply(s);
                cube(face.add(side.multiply(.067)),.068,.085,.076,4);
                for(int j=-1;j<=1;j++){
                    Vec3d knee=body.add(side.multiply(.22)).add(f.multiply(j*.15));
                    rod(body,knee,.018,.018,7);rod(knee,knee.add(side.multiply(.07)).add(0,-.17,0),.014,.014,7);
                }
                alpha=145;
                Vec3d wing=body.add(side.multiply(.39)).add(0,.11+.22*Math.sin(time*15),0).subtract(f.multiply(.18));
                rod(body,wing,.015,.15,5);alpha=255;
            }
        }
    }
    private static final java.util.Map<Boolean,net.minecraft.client.render.entity.model.PlayerEntityModel<net.minecraft.client.network.AbstractClientPlayerEntity>> bodies=new java.util.HashMap<>();
    // Draw the owner's skin on a separate model. Never change the live player's pose.
    private static final java.util.Map<Boolean,SeatedGear> gear=new java.util.HashMap<>();
    static void effigy(WorldRenderContext c,Entity e,Vec3d at,double k,float alpha,float yaw) {
        if(!(e instanceof net.minecraft.client.network.AbstractClientPlayerEntity player))return;
        var skin=player.getSkinTextures();
        boolean slim=skin.model()==net.minecraft.client.util.SkinTextures.Model.SLIM;
        var layer=slim?net.minecraft.client.render.entity.model.EntityModelLayers.PLAYER_SLIM:net.minecraft.client.render.entity.model.EntityModelLayers.PLAYER;
        var model=bodies.computeIfAbsent(slim,key->new net.minecraft.client.render.entity.model.PlayerEntityModel<>(
            GardenClient.mc().getEntityModelLoader().getModelPart(layer),key));
        model.child=false;
        var ms=c.matrixStack();
        Vec3d relative=at.subtract(c.camera().getPos());
        ms.push();
        boolean ritual=alpha==1;
        double lean=ritual?Balance.lean(k):.42;
        double height=ritual?Balance.hipHeight(k):.69;
        double back=ritual?Balance.hipBack(k):.18;
        ms.translate(relative.x,relative.y+height,relative.z);
        ms.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(180-yaw));
        ms.scale(-1,-1,1);
        ms.translate(0,-.75,0);
        // Pose only the original player parts, including both skin layers.
        model.body.pitch=(float)lean;
        double y=12-12*Math.cos(lean),z=16*back-12*Math.sin(lean);
        model.body.setPivot(0,(float)y,(float)z);
        model.head.setPivot(0,(float)y,(float)z);
        model.head.pitch=ritual?(float)Balance.bow(k):.18f;
        model.hat.copyTransform(model.head);
        model.jacket.copyTransform(model.body);
        for(int side:new int[]{-1,1}){
            var leg=side<0?model.rightLeg:model.leftLeg;
            var arm=side<0?model.rightArm:model.leftArm;
            if(ritual){
                leg.setPivot(side*(float)Balance.hipOffset(k),12,(float)(16*back-1.42*k));
                leg.pitch=(float)Balance.legPitch(k,side);
                leg.yaw=(float)Balance.legYaw(k,side);
                double lift=Balance.ease(Math.min(1,k*1.22));
                double close=Balance.ease((k-.22)/.78);
                arm.setPivot(side*5,(float)(y+2+6.65*k),(float)(z-1.6*k));
                arm.pitch=(float)(-2.65*lift);
                arm.yaw=(float)(side*(slim?.54:.58)*close);
            }else{
                leg.setPivot(side*1.9f,12,2.88f);
                leg.pitch=-.22f;
                leg.yaw=0;
                arm.setPivot(side*5,(float)y+2,(float)z);
                arm.pitch=-.38f;
                arm.yaw=0;
            }
        }
        model.rightSleeve.copyTransform(model.rightArm);
        model.leftSleeve.copyTransform(model.leftArm);
        model.rightPants.copyTransform(model.rightLeg);
        model.leftPants.copyTransform(model.leftLeg);
        var out=c.consumers().getBuffer(RenderLayer.getEntityTranslucent(skin.texture()));
        int light=WorldRenderer.getLightmapCoordinates(c.world(),net.minecraft.util.math.BlockPos.ofFloored(at.add(0,.9,0)));
        model.render(ms,out,light,OverlayTexture.DEFAULT_UV,1,1,1,alpha);
        gear.computeIfAbsent(slim,key->new SeatedGear(model,key)).render(ms,c.consumers(),light,player,c.tickDelta());
        ms.pop();
    }
    static void render(WorldRenderContext c) {
        if (c.consumers() == null) {
            return;
        }
        for(var v:GardenClient.views.values())if(v.rift>0)rubble(c,v);
        Mesh m = new Mesh(c, false);
        for (GardenClient.View v : GardenClient.views.values()) {
            for(var shot:v.shots)m.orb(shot,v.elapsed(m.dt));

        }
        if(Garden.EXTRA)for(var v:RiteClient.views.values())m.rite(c,v);
        Guardian model=new Guardian(c);
        for(var v:GardenClient.views.values()){
            Entity e=c.world().getEntityById(v.id);
            boolean first=e==GardenClient.mc().getCameraEntity()&&!c.camera().isThirdPerson();
            if(e!=null&&!e.isInvisible()){
                if(v.giant){
                    float yaw=v.gait.last==null?e.getYaw(m.dt):net.minecraft.util.math.MathHelper.lerpAngleDegrees(m.dt,v.gait.oldYaw,v.gait.yaw);
                    Vec3d f=Vec3d.fromPolar(0,yaw);
                    if(first)model.claws(e.getRotationVec(m.dt),Vec3d.fromPolar(0,e.getYaw(m.dt)).crossProduct(UP),v);
                    else model.draw(e.getLerpedPos(m.dt),f,f.crossProduct(UP),v,true,e,1);
                }else if(v.cast>0||v.returning>0){
                    float yaw=v.returning>0?net.minecraft.util.math.MathHelper.lerpAngleDegrees((float)(1-v.bend(m.dt)),v.homeYaw,e.getYaw(m.dt)):v.homeYaw;
                    Vec3d p=e.getLerpedPos(m.dt);
                    model.roots(p,yaw,v.bend(m.dt),!first,SeatedGear.hasHat(e));
                    double rise=v.rise(m.dt);
                    if(rise>0){
                        Vec3d f=Vec3d.fromPolar(0,yaw);
                        model.draw(p.add(f.multiply(v.emerge)),f,f.crossProduct(UP),v,true,e,rise);
                    }
                }else if(!Garden.EXTRA||!RiteClient.hidden(v.id)&&!RiteClient.hasWings(v.id)){
                    float yaw=e instanceof LivingEntity le?net.minecraft.util.math.MathHelper.lerpAngleDegrees(m.dt,le.prevBodyYaw,le.bodyYaw):e.getYaw(m.dt);
                    model.tendrils(e.getLerpedPos(m.dt),yaw,0,e,v,v.held<0?null:m.center(v.held),first);
                }
            }
            if(v.alt==null||v.alt.squaredDistanceTo(m.cam)>4096)continue;
            if(v.giant){
                if(e!=null&&!e.isInvisible())model.roots(v.alt,v.homeYaw,1,!first||v.alt.squaredDistanceTo(m.cam)>5,SeatedGear.hasHat(e));
            }else if(v.alt.squaredDistanceTo(m.cam)>7&&(e==null||e.squaredDistanceTo(v.alt)>2.25)){
                Vec3d f=Vec3d.fromPolar(0,v.parkedYaw);
                model.draw(v.alt,f,f.crossProduct(UP),v,false,null,1);
            }
        }
        if(Garden.EXTRA)for(var v:RiteClient.views.values())RitePose.wings(model,v);
        if(Garden.EXTRA)ExtraScene.scene(model);
        model.finish();
        for(var v:GardenClient.views.values()){
            Entity e=c.world().getEntityById(v.id);
            if(e==null||e.isInvisible())continue;
            boolean first=e==GardenClient.mc().getCameraEntity()&&!c.camera().isThirdPerson();
            if((v.cast>0||v.returning>0)&&!first){
                float yaw=v.returning>0?net.minecraft.util.math.MathHelper.lerpAngleDegrees((float)(1-v.bend(m.dt)),v.homeYaw,e.getYaw(m.dt)):v.homeYaw;
                effigy(c,e,e.getLerpedPos(m.dt),v.bend(m.dt),1,yaw);
            }
            if(v.giant&&v.alt!=null&&v.alt.squaredDistanceTo(m.cam)<4096&&(!first||v.alt.squaredDistanceTo(m.cam)>5))
                effigy(c,e,v.alt,1,1,v.homeYaw);
        }
        if(Garden.EXTRA)for(var v:RiteClient.views.values())RitePose.draw(c,v);
        Mesh.hitboxes(c);
        Mesh flora = new Mesh(c, true);
        for (GardenClient.View v : GardenClient.views.values()) {
            for (GardenClient.Flower f : v.flowers) {
                flora.illumination=WorldRenderer.getLightmapCoordinates(c.world(),net.minecraft.util.math.BlockPos.ofFloored(f.pos().add(0,.6,0)));
                flora.flower(f);
            }
        }
        Guardian.drawLights(c,flora.cam,flora.matrix,flora.pollen);
    }
}


