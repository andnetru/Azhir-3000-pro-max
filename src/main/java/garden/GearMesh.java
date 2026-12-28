package garden;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.render.*;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

import static java.lang.Math.*;

/** Item-space geometry. One model unit is 1/16 of a block. */
public final class GearMesh {
    private static final Vec3d X=new Vec3d(1,0,0),Y=new Vec3d(0,1,0),Z=new Vec3d(0,0,1);
    private record Face(Vec3d a,Vec3d b,Vec3d c,Vec3d d,int color,float u,float v,float u2,float v2){}
    private final List<Face> faces=new ArrayList<>();
    private static final GearMesh KNIFE=Garden.EXTRA?knife():null,FOOD=burger(),ROD=lure();
    private static final RenderLayer SOLID=RenderLayer.getEntityCutoutNoCull(Garden.id("textures/gear.png"));
    static Vec3d v(double x,double y,double z){return new Vec3d(x,y,z);}
    void quad(Vec3d a,Vec3d b,Vec3d c,Vec3d d,int color){
        textured(a,b,c,d,color,7,0,0,1,1);
    }
    void textured(Vec3d a,Vec3d b,Vec3d c,Vec3d d,int color,int tile,double u,double v,double u2,double v2){
        float base=(32*tile+.5f)/256;
        faces.add(new Face(a,b,c,d,color,base+(float)u*31/256,(float)(.5+63*v)/64,
            base+(float)u2*31/256,(float)(.5+63*v2)/64));
    }
    void join(Vec3d[] a,Vec3d[] b,int color,double v,double v2){
        int tile=switch(color){
            case 0x211e2c,0x423e4c,0x393742->2;
            case 0xffac45,0xdf8536->3;
            case 0x743420->4;
            case 0x89b72f,0x599722,0xd94728,0xffbb25->5;
            case 0xbc6c36,0x522d23,0x473642->6;
            default->1;
        };
        for(int i=0;i<a.length;i++){
            int next=(i+1)%a.length;
            double k=.84+.14*cos((i+.5)*2*PI/a.length-.57);
            int count=tile>=3&&tile<=5?2:a.length;
            textured(a[i],a[next],b[next],b[i],Guardian.scale(color,k),tile,(double)(i%count)/count,v,(double)(i%count+1)/count,v2);
        }
    }
    void sweep(Vec3d[] path,Vec3d axis,int sides,int color,double... radii){
        Vec3d[] prev=null;
        for(int i=0;i<path.length;i++){
            Vec3d dir=path[min(path.length-1,i+1)].subtract(path[max(0,i-1)]).normalize();
            Vec3d cross=dir.crossProduct(axis).normalize();
            axis=cross.crossProduct(dir);
            Vec3d[] ring=new Vec3d[sides];
            for(int j=0;j<sides;j++)ring[j]=path[i].add(Guardian.polar(axis,cross,j*PI*2/sides).multiply(radii[i]));
            if(prev!=null)join(prev,ring,color,(i-1d)/(path.length-1),(double)i/(path.length-1));
            prev=ring;
        }
    }
    void bar(Vec3d a,Vec3d b,double r,int color){
        Vec3d axis=abs(b.subtract(a).normalize().x)<.92?X:Z;
        sweep(new Vec3d[]{a,a.lerp(b,.045),a.lerp(b,.955),b},axis,8,color,0,r,r,0);
    }
    void disk(double x,double y,double z,double height,double r,int color){
        sweep(new Vec3d[]{v(x,y,z),v(x,y+.10*height,z),v(x,y+.83*height,z),v(x,y+height,z)},
            X,14,color,0,r,r,0);
    }

    private static GearMesh knife(){
        GearMesh m=new GearMesh();
        m.sweep(new Vec3d[]{v(0,-3.6,0),v(0,-3.35,0),v(0,-2.8,0),v(0,-1.7,0),v(0,1.76,0),v(0,2.4,0)},
            X,10,0x211e2c,0,.69,.65,.52,.62,.44);
        for(int i=0;i<8;i++){
            double y=-2.86+i*.57;
            m.sweep(new Vec3d[]{v(0,y-.06,0),v(0,y+.04,0),v(0,y+.26,0)},X,10,
                i%2==0?0x554955:0x383344,.53,.648,.565);
        }
        m.disk(0,-3.53,0,.48,.716,0x858796);
        m.disk(0,1.49,0,.44,.69,0xb5b3b9);
        m.bar(v(0,2.19,-.60),v(0,2.19,.60),.47,0x888793);
        m.bar(v(0,2.19,-.692),v(0,2.19,.692),.23,0x373544);
        m.bar(v(0,2.19,-.735),v(0,2.19,.735),.09,0xb7bac4);
        // Twin quillons curl back over the shoulders of the two blades.
        for(int sign:new int[]{-1,1}){
            m.sweep(new Vec3d[]{v(0,2.19,0),v(sign*1.35,2.24,0),v(sign*2.52,2.32,0),
                v(sign*3.13,2.54,0),v(sign*3.32,2.99,0),v(sign*3.18,3.54,0),
                v(sign*2.76,3.96,0),v(sign*2.47,4.11,0)},Z,8,0xb3b4bf,.53,.47,.348,.31,.255,.20,.127,0);
            m.bar(v(sign*.92,2.21,-.475),v(sign*.92,2.21,.475),.138,0x4c4a59);
            // Separate solid blade sections. The gap goes all the way through.
            double[][] rows={{2.41,.155,1.13,.26},{3.59,.16,1.81,.275},{4.32,.17,1.44,.24},
                {6.4,.175,1.24,.21},{10.4,.21,.76,.151},{13.6,.25,.25,0}};
            Vec3d[] prev=null;
            double prior=0;
            double[] across={0,.64,1,.64,0};
            for(double[] row:rows){
                double y=row[0],lo=row[1]*sign,hi=row[2]*sign,d=row[3],ridge=lo+(hi-lo)*.62;
                Vec3d[] ring={v(lo,y,d*.58),v(ridge,y,d),v(hi,y,0),v(ridge,y,-d),v(lo,y,-d*.58)};
                int[] tones={0x99a6bf,0xffffff,0xfafcff,0x8795b2,0x30293e};
                if(prev!=null)for(int j=0;j<5;j++){
                    int next=(j+1)%5;
                    m.textured(prev[j],prev[next],ring[next],ring[j],tones[j],0,across[j],prior,across[next],(y-2.41)/11.19);
                }
                prior=(y-2.41)/11.19;
                prev=ring;
            }
        }
        return m;
    }

    private static GearMesh burger(){
        GearMesh m=new GearMesh();
        m.disk(0,-2.44,0,1.06,3.85,0xdf8536);
        m.disk(0,-1.52,0,.93,4.06,0x743420);
        m.disk(0,-.67,0,.35,4.02,0xffbb25);
        m.disk(0,-.38,0,.46,3.93,0xd94728);
        for(int j=0;j<14;j++){
            double a=2*PI*j/14;
            m.disk(3.43*cos(a),-.02+.09*sin(3*a),3.43*sin(a),.44,.99,j%2==1?0x89b72f:0x599722);
            if(j%4==0){
                Vec3d edge=v(4.32*cos(a),-1.11,4.32*sin(a));
                m.quad(v(3.99*cos(a-.29),-.46,3.99*sin(a-.29)),edge,edge,
                    v(3.99*cos(a+.29),-.46,3.99*sin(a+.29)),0xffd433);
            }
        }
        m.sweep(new Vec3d[]{v(0,.29,0),v(0,.36,0),v(0,1.18,0),v(0,1.97,0),v(0,2.43,0),v(0,2.58,0)},
            X,14,0xffac45,0,4.06,3.98,3.31,2.14,0);
        for(int j=0;j<16;j++){
            double a=j*2.4,r=j%2==0?1.44:2.86;
            Vec3d seed=v(r*cos(a),r<2?2.54:2.19,r*sin(a));
            Vec3d d=v(.24*cos(a+.73),-.094,.24*sin(a+.73));
            m.bar(seed.subtract(d),seed.add(d),.105,0xffedb5);
        }
        return m;
    }
    private static GearMesh lure(){
        GearMesh m=new GearMesh();
        // HeadFeatureRenderer already rotates the item. Negative Z is forward.
        Vec3d a=v(0,6.65,3.45),b=v(0,7.99,-3.6),c=v(0,8.94,-10),d=v(0,8.61,-16.3);
        m.sweep(new Vec3d[]{a,b,c,d},X,8,0xbc6c36,.54,.43,.29,.145);
        m.bar(a,a.lerp(b,.68),.66,0x522d23);
        m.bar(v(0,5.75,0),v(0,7.6,0),1.06,0x473642);
        for(Vec3d ring:new Vec3d[]{a.lerp(b,.73),b,c,d})m.bar(ring.add(0,0,.26),ring.add(0,0,-.26),
            ring==d?.25:ring==c?.40:.58,0xe5ad58);
        m.bar(d.add(0,.2,0),v(0,1.96,d.z),.082,0x392730);
        Vec3d shift=v(0,1.07,d.z);
        for(Face f:FOOD.faces)m.faces.add(new Face(f.a.add(shift),f.b.add(shift),f.c.add(shift),f.d.add(shift),f.color,f.u,f.v,f.u2,f.v2));
        return m;
    }

    private static void point(VertexConsumer out,org.joml.Matrix4f matrix,Vec3d pos,int rgb,int light,int overlay,float u,float w){
        out.vertex(matrix,(float)pos.x,(float)pos.y,(float)pos.z)
            .color(rgb>>16&255,rgb>>8&255,rgb&255,255).texture(u,w)
            .overlay(overlay).light(light).normal(0,1,0).next();
    }
    public static boolean draw(ItemStack stack,ModelTransformationMode mode,boolean left,MatrixStack matrices,
                               VertexConsumerProvider buffers,int light,int overlay){
        if(mode==ModelTransformationMode.HEAD && (stack.isOf(Feast.RITUAL_HAT)||stack.isOf(Feast.HAT))){
            matrices.push();
            var axes=matrices.peek().getPositionMatrix().getScale(new org.joml.Vector3f());
            float width=stack.isOf(Feast.HAT)?1.24f:1;
            matrices.scale(1.6f*width*axes.y/axes.x,1.6f,1.6f*axes.y/axes.z);
            new Guardian(matrices.peek().getPositionMatrix(),buffers).hatShape(new Vec3d(0,.187,0),new Vec3d(0,0,-1),Guardian.EAST,Guardian.UP,1);
            matrices.pop();
            return true;
        }
        boolean knife=Garden.EXTRA&&stack.isOf(Rituals.DAGGER),rod=stack.isOf(Feast.ROD);
        if(!knife&&!rod&&!stack.isOf(Feast.BURGER))return false;
        if(mode==ModelTransformationMode.GUI)return false;
        GearMesh mesh=knife?KNIFE:rod?ROD:FOOD;
        matrices.push();
        boolean first=mode.isFirstPerson();
        boolean held=first||mode==ModelTransformationMode.THIRD_PERSON_LEFT_HAND||mode==ModelTransformationMode.THIRD_PERSON_RIGHT_HAND;
        int side=left?-1:1;
        float scale=1;
        if(mode==ModelTransformationMode.HEAD){
            if(mesh==FOOD)matrices.translate(0,.54,0);
            // Counter the extra body width applied by the Azhir player renderer.
            var size=matrices.peek().getPositionMatrix().getScale(new org.joml.Vector3f());
            if(size.x>1.65f*size.y)matrices.scale(.58f,1,1);
            if(rod)matrices.scale(1,1.08f,1);
        }else if(knife){
            if(held){
                scale=first?.76f:.91f;
                if(first){
                    RitePose.firstPerson(matrices,side);
                    matrices.translate(-side*.099,.102,.038);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side*31));
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side*14));
                }else{
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(19));
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side*62));
                }
            }else{
                scale=mode==ModelTransformationMode.GROUND?.55f:1;
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-39));
                matrices.translate(0,-.256*scale,0);
            }
        }else if(rod){
            scale=held?.57f:.37f;
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(39));
            matrices.translate(0,-.225,.115);
        }else scale=held?1:.73f;
        matrices.scale(scale/16,scale/16,scale/16);
        mesh.render(matrices,buffers,stack.hasGlint(),light,overlay);
        matrices.pop();
        return true;
    }
    static void posedKnife(MatrixStack ms,VertexConsumerProvider buffers,int light,float unit){
        ms.push();
        ms.scale(unit,unit,unit);
        KNIFE.render(ms,buffers,false,light,OverlayTexture.DEFAULT_UV);
        ms.pop();
    }
    static void obstruction(net.minecraft.client.gui.DrawContext gui,int x,int y,int size){
        gui.draw();
        var matrices=gui.getMatrices();
        matrices.push();
        matrices.translate(x,y,210);
        float unit=size/9f;
        matrices.scale(unit,-unit,unit);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(13));
        FOOD.render(matrices,gui.getVertexConsumers(),false,0xf000f0,OverlayTexture.DEFAULT_UV);
        matrices.pop();
        gui.draw();
    }
    private void render(MatrixStack matrices,VertexConsumerProvider buffers,boolean glint,int light,int overlay){
        var mat=matrices.peek().getPositionMatrix();
        var out=net.minecraft.client.render.item.ItemRenderer.getItemGlintConsumer(buffers,SOLID,true,glint);
        for(Face f:faces){
            point(out,mat,f.a,f.color,light,overlay,f.u,f.v);
            point(out,mat,f.b,f.color,light,overlay,f.u2,f.v);
            point(out,mat,f.c,f.color,light,overlay,f.u2,f.v2);
            point(out,mat,f.d,f.color,light,overlay,f.u,f.v2);
        }
    }
}


