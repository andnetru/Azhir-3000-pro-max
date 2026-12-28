package garden;

import net.minecraft.block.*;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.registry.*;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.*;
import net.minecraft.world.*;
import org.joml.Vector3f;

final class NightBloom extends Block {
    static final IntProperty MASK=IntProperty.of("petals",1,15);
    final boolean layered;
    static NightBloom create(String name,boolean layered){
        return Registry.register(Registries.BLOCK,Garden.id(name),new NightBloom(layered));
    }
    private NightBloom(boolean small){
        super(AbstractBlock.Settings.create().noCollision().nonOpaque().breakInstantly().sounds(BlockSoundGroup.GRASS)
            .luminance(s->small?2:6).pistonBehavior(net.minecraft.block.piston.PistonBehavior.DESTROY));
        layered=small;
        setDefaultState(getStateManager().getDefaultState().with(MASK,1));
    }
    @Override public void appendProperties(StateManager.Builder<Block,BlockState> builder){builder.add(MASK);}
    @Override public boolean canPlaceAt(BlockState state,WorldView w,BlockPos pos){
        return !layered?w.getBlockState(pos.down()).isOf(Grove.MOSS):w.getBlockState(pos.down()).isSideSolidFullSquare(w,pos.down(),Direction.UP);
    }
    @Override public boolean canReplace(BlockState s,ItemPlacementContext context){
        return layered&&s.get(MASK)!=15&&context.getStack().isOf(asItem())&&!context.shouldCancelInteraction();
    }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx){
        BlockState old=ctx.getWorld().getBlockState(ctx.getBlockPos());
        int mask=old.isOf(this)?old.get(MASK):0;
        int dir=switch(ctx.getHorizontalPlayerFacing()){case NORTH->0;case EAST->1;case SOUTH->2;default->3;};
        return getDefaultState().with(MASK,layered?Balance.quadrant(mask,dir):1);
    }
    @Override public BlockState getStateForNeighborUpdate(BlockState s,Direction face,BlockState n,WorldAccess w,BlockPos pos,BlockPos neighbor){
        return face==Direction.DOWN&&!canPlaceAt(s,w,pos)?Blocks.AIR.getDefaultState():s;
    }
    @Override public VoxelShape getOutlineShape(BlockState s,BlockView w,BlockPos p,ShapeContext ctx){
        return layered?Block.createCuboidShape(0,0,0,16,2,16):Block.createCuboidShape(2,0,2,14,15,14);
    }
    @Override public void randomDisplayTick(BlockState s,World w,BlockPos p,net.minecraft.util.math.random.Random random){
        if(layered&&random.nextBoolean())return;
        w.addParticle(new DustParticleEffect(new Vector3f(.68f,.21f,1f),layered?.47f:.74f),p.getX()+.2+.6*random.nextDouble(),p.getY()+(layered?.12:.72),p.getZ()+.2+.6*random.nextDouble(),0,.011,0);
    }
}
