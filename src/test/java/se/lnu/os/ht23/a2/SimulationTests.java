package se.lnu.os.ht23.a2;

import org.junit.jupiter.api.Test;
import se.lnu.os.ht23.a2.provided.abstract_.Instruction;
import se.lnu.os.ht23.a2.provided.data.BlockInterval;
import se.lnu.os.ht23.a2.provided.data.StrategyType;
import se.lnu.os.ht23.a2.provided.instructions.AllocationInstruction;
import se.lnu.os.ht23.a2.provided.instructions.CompactInstruction;
import se.lnu.os.ht23.a2.provided.instructions.DeallocationInstruction;
import se.lnu.os.ht23.a2.provided.interfaces.SimulationInstance;
import se.lnu.os.ht23.a2.required.MemoryImpl;
import se.lnu.os.ht23.a2.required.SimulationInstanceImpl;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class SimulationTests {
  @Test // Should be the only one working before starting your implementation
  void dummyTest() {
    SimulationInstance sim = new SimulationInstanceImpl(
        new ArrayDeque<>(),
        new MemoryImpl(10),
        StrategyType.BEST_FIT);
    sim.runAll();
    assertTrue(sim.getExceptions().isEmpty());
    assertNotEquals(StrategyType.WORST_FIT, sim.getStrategyType());
    System.out.println(sim);
  }

  @Test
  void oneInstructionTest() {
    Queue<Instruction> instr = new ArrayDeque<>();
    instr.add(new CompactInstruction());
    SimulationInstance sim = new SimulationInstanceImpl(
        instr,
        new MemoryImpl(10),
        StrategyType.BEST_FIT);
    assertEquals(1, sim.getInstructions().size());
    assertInstanceOf(CompactInstruction.class, sim.getInstructions().peek());
    sim.runAll();
    assertEquals(0, sim.getInstructions().size());
    assertNull(sim.getInstructions().peek());
  }

  @Test
  void twoInstructionsTest() {
    Queue<Instruction> instr = new ArrayDeque<>(Arrays.asList(
        new DeallocationInstruction(100),
        new AllocationInstruction(1, 5)));
    SimulationInstance sim = new SimulationInstanceImpl(
        instr,
        new MemoryImpl(10),
        StrategyType.FIRST_FIT);
    assertEquals(2, sim.getInstructions().size());
    assertInstanceOf(DeallocationInstruction.class, sim.getInstructions().peek());
    assertEquals(100, ((DeallocationInstruction) Objects.requireNonNull(sim.getInstructions().peek())).getBlockId());
    sim.run(1);
    assertEquals(1, sim.getInstructions().size());
    assertEquals(1, sim.getExceptions().size());
    assertEquals(10, sim.getExceptions().get(0).getAllocatableMemoryAtException());
    assertEquals(DeallocationInstruction.class, sim.getExceptions().get(0).getInstructionType());
    assertInstanceOf(AllocationInstruction.class, sim.getInstructions().peek());
    assertEquals(1, ((AllocationInstruction) Objects.requireNonNull(sim.getInstructions().peek())).getBlockId());
    assertEquals(5, ((AllocationInstruction) Objects.requireNonNull(sim.getInstructions().peek())).getDimension());
    sim.runAll();
    assertEquals(0, sim.getInstructions().size());
    assertNull(sim.getInstructions().peek());
    assertFalse(sim.getMemory().containsBlock(2));
    assertEquals(5, sim.getMemory().blockDimension(1));
    assertEquals(0, sim.getMemory().getBlockInterval(1).getLowAddress());
    assertEquals(4, sim.getMemory().getBlockInterval(1).getHighAddress());
    assertTrue(sim.getMemory().neighboringBlocks(1).isEmpty());
    assertEquals(1, sim.getMemory().freeSlots().size());
    assertTrue(sim.getMemory().freeSlots().contains(new BlockInterval(5, 9)));
    assertEquals(0, sim.getMemory().fragmentation());
  }








  // OUR OWN IMPLEMENTED TESTS BASED ON COMMENTS FROM MYMOODLE.
  @Test
  void testScenario1() {
    Queue<Instruction> instr = new ArrayDeque<>(Arrays.asList(
        new AllocationInstruction(100, 1000),
        new AllocationInstruction(1, 500),
        new DeallocationInstruction(100),
        new AllocationInstruction(2, 200),
        new CompactInstruction(),
        new DeallocationInstruction(2),
        new AllocationInstruction(3, 500),
        new DeallocationInstruction(1),
        new AllocationInstruction(4, 100),
        new CompactInstruction()));

    SimulationInstance sim = new SimulationInstanceImpl(instr, new MemoryImpl(2000),
        StrategyType.FIRST_FIT);

    sim.runAll();

    System.out.println(sim.getMemory());
    System.out.println(sim.getExceptions());

    assertEquals(0, sim.getInstructions().size());
    assertNull(sim.getInstructions().peek());

    assertFalse(sim.getMemory().containsBlock(1));
    assertFalse(sim.getMemory().containsBlock(2));
    assertTrue(sim.getMemory().containsBlock(3));
    assertTrue(sim.getMemory().containsBlock(4));
    assertFalse(sim.getMemory().containsBlock(100));
  }

  @Test
  void testScenario2() {
    Queue<Instruction> instr = new ArrayDeque<>(Arrays.asList(
        new AllocationInstruction(100, 600),
        new AllocationInstruction(1, 200),
        new AllocationInstruction(2, 200),
        new DeallocationInstruction(1),
        new DeallocationInstruction(10),
        new AllocationInstruction(3, 100),
        new AllocationInstruction(4, 100),
        new CompactInstruction(),
        new DeallocationInstruction(3),
        new AllocationInstruction(5, 200),
        new DeallocationInstruction(5),
        new DeallocationInstruction(4),
        new AllocationInstruction(6, 200)));

    SimulationInstance sim = new SimulationInstanceImpl(instr, new MemoryImpl(500),
        StrategyType.FIRST_FIT);

    sim.runAll();

    System.out.println(sim.getMemory());
    System.out.println(sim.getExceptions());

    assertEquals(0, sim.getInstructions().size());
    assertNull(sim.getInstructions().peek());

    assertFalse(sim.getMemory().containsBlock(1));
    assertTrue(sim.getMemory().containsBlock(2));
    assertFalse(sim.getMemory().containsBlock(3));
    assertFalse(sim.getMemory().containsBlock(4));
    assertFalse(sim.getMemory().containsBlock(5));
    assertTrue(sim.getMemory().containsBlock(6));
    assertFalse(sim.getMemory().containsBlock(100));
  }

  @Test
  void testScenario3() {

    Queue<Instruction> instr = new ArrayDeque<>(Arrays.asList(
        new AllocationInstruction(100, 600),
        new AllocationInstruction(1, 200),
        new AllocationInstruction(2, 200),
        new DeallocationInstruction(1),
        new DeallocationInstruction(10),
        new AllocationInstruction(3, 100),
        new AllocationInstruction(4, 100),
        new CompactInstruction(),
        new DeallocationInstruction(3),
        new AllocationInstruction(5, 200),
        new DeallocationInstruction(5),
        new DeallocationInstruction(4),
        new AllocationInstruction(6, 200)));

    SimulationInstance sim = new SimulationInstanceImpl(instr, new MemoryImpl(50),
        StrategyType.FIRST_FIT);

    sim.runAll();

    System.out.println(sim.getMemory());
    System.out.println(sim.getExceptions());

    assertEquals(0, sim.getInstructions().size());
    assertNull(sim.getInstructions().peek());

    assertFalse(sim.getMemory().containsBlock(1));
    assertFalse(sim.getMemory().containsBlock(2));
    assertFalse(sim.getMemory().containsBlock(3));
    assertFalse(sim.getMemory().containsBlock(4));
    assertFalse(sim.getMemory().containsBlock(5));
    assertFalse(sim.getMemory().containsBlock(6));
    assertFalse(sim.getMemory().containsBlock(100));
  }

  @Test
  void testScenario4() {
    Queue<Instruction> instr = new ArrayDeque<>(Arrays.asList(
        new AllocationInstruction(100, 60),
        new AllocationInstruction(1, 40),
        new AllocationInstruction(2, 30),
        new AllocationInstruction(3, 30),
        new AllocationInstruction(4, 60),
        new DeallocationInstruction(100),
        new DeallocationInstruction(3),
        new AllocationInstruction(5, 20),
        new AllocationInstruction(6, 40),
        new DeallocationInstruction(4),
        new AllocationInstruction(7, 10),
        new AllocationInstruction(8, 60),
        new AllocationInstruction(9, 40),
        new CompactInstruction(),
        new DeallocationInstruction(8),
        new AllocationInstruction(10, 30),
        new DeallocationInstruction(6),
        new DeallocationInstruction(9)));

    SimulationInstance sim = new SimulationInstanceImpl(instr, new MemoryImpl(200),
        StrategyType.BEST_FIT);

    sim.runAll();

    System.out.println(sim.getMemory());
    System.out.println(sim.getExceptions());

    assertEquals(0, sim.getInstructions().size());
    assertNull(sim.getInstructions().peek());
    
    assertTrue(sim.getMemory().containsBlock(1));
    assertTrue(sim.getMemory().containsBlock(2));
    assertFalse(sim.getMemory().containsBlock(3));
    assertFalse(sim.getMemory().containsBlock(4));
    assertTrue(sim.getMemory().containsBlock(5));
    assertFalse(sim.getMemory().containsBlock(6));
    assertTrue(sim.getMemory().containsBlock(7));
    assertFalse(sim.getMemory().containsBlock(8));
    assertFalse(sim.getMemory().containsBlock(9));
    assertTrue(sim.getMemory().containsBlock(10));
    assertFalse(sim.getMemory().containsBlock(100));

    assertEquals(0, sim.getMemory().blockDimension(0));

    Set<Integer> expectedNeighbors = new HashSet<>(Arrays.asList(10, 2));
    assertEquals(expectedNeighbors, sim.getMemory().neighboringBlocks(7));

    assertEquals(0.4285714285714286, sim.getMemory().fragmentation());

  }

}
