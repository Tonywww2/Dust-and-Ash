package com.tonywww.dustandash.content.reactor.beam;

import com.tonywww.dustandash.content.reactor.ReactorBlockEntities;
import com.tonywww.dustandash.core.machine.MachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Holds slow neutrons. It is open at the top, because gravity is enough to keep them in. They come in at the back and leave at
 * the front, and a comparator reads how many there are.
 */
public class NeutronContainer extends MachineBlock<NeutronContainerEntity> {
    /** How high the glow stands, from nothing to the brim. */
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 6);
    private static final int LIGHT_PER_LEVEL = 2;
    private static final VoxelShape SHAPE = Shapes.join(Shapes.block(), Block.box(3, 3, 3, 13, 16, 13), BooleanOp.ONLY_FIRST);

    private final ContainerGrade grade;

    public NeutronContainer(Properties properties, ContainerGrade grade) {
        super(properties, same -> new NeutronContainer(same, grade), NeutronContainerEntity.class,
            ReactorBlockEntities.NEUTRON_CONTAINER_ENTITY, NeutronContainerEntity::tick);
        this.grade = grade;
        registerDefaultState(defaultBlockState().setValue(LEVEL, 0));
    }

    public ContainerGrade getGrade() {
        return grade;
    }

    public static int light(BlockState state) {
        return state.getValue(LEVEL) * LIGHT_PER_LEVEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LEVEL);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean hasComparatorSignal() {
        return true;
    }

    @Override
    protected int comparatorSignal(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof NeutronContainerEntity container ? container.getComparatorSignal() : 0;
    }
}
