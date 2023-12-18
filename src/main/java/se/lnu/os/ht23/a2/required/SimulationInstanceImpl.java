package se.lnu.os.ht23.a2.required;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import se.lnu.os.ht23.a2.provided.abstract_.Instruction;
import se.lnu.os.ht23.a2.provided.data.StrategyType;
import se.lnu.os.ht23.a2.provided.exceptions.InstructionException;
import se.lnu.os.ht23.a2.provided.instructions.AllocationInstruction;
import se.lnu.os.ht23.a2.provided.instructions.CompactInstruction;
import se.lnu.os.ht23.a2.provided.instructions.DeallocationInstruction;
import se.lnu.os.ht23.a2.provided.interfaces.Memory;
import se.lnu.os.ht23.a2.provided.interfaces.SimulationInstance;

/**
 * A class that implements the SimulationInstance interface.
 */
public class SimulationInstanceImpl implements SimulationInstance {
  private Queue<Instruction> remainingInstructions;
  private final MemoryImpl memory;
  private final StrategyType strategyType;
  private List<InstructionException> instructionExceptions;

  /**
   * Constructs a new SimulationInstanceImpl object with the specified instructions, memory and
   * strategy type.
   *
   * @param instructions The instructions to be executed.
   * @param memory       The memory to be used.
   * @param strategyType The strategy type to be used.
   */
  public SimulationInstanceImpl(Queue<Instruction> instructions, MemoryImpl memory,
      StrategyType strategyType) {
    this.remainingInstructions = instructions;
    this.memory = memory;
    this.strategyType = strategyType;
    this.instructionExceptions = new ArrayList<>();
  }

  @Override
  public void runAll() {
    while (!remainingInstructions.isEmpty()) {
      Instruction instruction = remainingInstructions.poll();
      try {
        processInstruction(instruction);
      } catch (InstructionException e) {
        instructionExceptions.add(e);
      }
    }
  }

  @Override
  public void run(int steps) {
    for (int i = 0; i < steps && !remainingInstructions.isEmpty(); i++) {
      Instruction instruction = remainingInstructions.poll();
      try {
        processInstruction(instruction);
      } catch (InstructionException e) {
        instructionExceptions.add(e);
      }
    }
  }

  private void processInstruction(Instruction instruction) throws InstructionException {
    if (instruction instanceof AllocationInstruction) {
      AllocationInstruction allocationInstruction = (AllocationInstruction) instruction;
      memory.allocate(allocationInstruction.getBlockId(), allocationInstruction.getDimension(),
          strategyType);
    } else if (instruction instanceof DeallocationInstruction) {
      DeallocationInstruction deallocationInstruction = (DeallocationInstruction) instruction;
      boolean deallocationSuccess = memory.deallocate(deallocationInstruction.getBlockId());
      if (!deallocationSuccess) {
        int maxAllocatableMemory = memory.calculateMaxAllocatableMemory();
        throw new InstructionException(instruction, maxAllocatableMemory);
      }
    } else if (instruction instanceof CompactInstruction) {
      memory.compact();
    } else {
      throw new InstructionException(instruction, memory.calculateMaxAllocatableMemory());
    }
  }

  @Override
  public Memory getMemory() {
    return this.memory;
  }

  @Override
  public Queue<Instruction> getInstructions() {
    return this.remainingInstructions;
  }

  @Override
  public StrategyType getStrategyType() {
    return this.strategyType;
  }

  @Override
  public List<InstructionException> getExceptions() {
    return this.instructionExceptions;
  }

  @Override
  public String toString() {
    return "Simulation Details:\n"
        + "Strategy: " + strategyType + "\n"
        + "List of Remaining Instructions: " + remainingInstructions + "\n"
        + "Current Memory Structure:\n\n" + memory + "\n"
        + "List of Occurred Exceptions: " + instructionExceptions;
  }
}
