package garden;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

/** Flat GUI sprites for the four items whose world models have custom geometry. */
public final class ItemIcons {
    private static net.minecraft.client.gl.ShaderProgram poison;
    private static final Identifier SKULL=Garden.id("textures/item/skull.png");
    private static final RenderLayer APPLE=icon("death_apple",new Identifier("minecraft","textures/item/apple.png"),true);
    private static final RenderLayer HAT=icon("azhir_hat"), ROD=icon("lure"), DAGGER=icon("dagger");

    static void init(){
        CoreShaderRegistrationCallback.EVENT.register(context ->
            context.register(Garden.id("poison"),VertexFormats.POSITION_TEXTURE,program->poison=program));
    }

    private static RenderLayer icon(String name){
        return icon(name,Garden.id("textures/item/"+name+".png"),false);
    }
    private static RenderLayer icon(String name,Identifier texture,boolean apple){
        return new RenderLayer("garden_icon_"+name,VertexFormats.POSITION_TEXTURE,VertexFormat.DrawMode.QUADS,256,false,false,()->{
            RenderSystem.setShader(()->apple?poison:GameRenderer.getPositionTexProgram());
            RenderSystem.setShaderTexture(0,texture);
            if(apple)RenderSystem.setShaderTexture(1,SKULL);
            RenderSystem.enableDepthTest();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
        },()->{
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
        }){};
    }
    public static boolean draw(ItemStack stack,MatrixStack matrices,VertexConsumerProvider buffers){
        RenderLayer layer=Garden.EXTRA&&stack.isOf(Orchard.APPLE)?APPLE:Garden.EXTRA&&stack.isOf(Rituals.DAGGER)?DAGGER:
            (stack.isOf(Feast.HAT)||stack.isOf(Feast.RITUAL_HAT))?HAT:stack.isOf(Feast.ROD)?ROD:null;
        if(layer==null||stack.hasGlint()||(layer==APPLE&&poison==null))return false;
        var m=matrices.peek().getPositionMatrix();
        var out=buffers.getBuffer(layer);
        out.vertex(m,-.5f,.5f,0).texture(0,0).next();
        out.vertex(m,-.5f,-.5f,0).texture(0,1).next();
        out.vertex(m,.5f,-.5f,0).texture(1,1).next();
        out.vertex(m,.5f,.5f,0).texture(1,0).next();
        return true;
    }
}

