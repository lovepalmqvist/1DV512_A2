package se.lnu.os.ht23.a2.required;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import se.lnu.os.ht23.a2.provided.data.BlockInterval;
import se.lnu.os.ht23.a2.provided.data.StrategyType;
import se.lnu.os.ht23.a2.provided.interfaces.Memory;

/**
 * A class that implements the Memory interface.
 */
public class MemoryImpl implements Memory {

  private final int size;
  private byte[] memory;
  private Map<Integer, Integer> allocatedBlocks;

  /**
   * Constructs a new MemoryImpl object with the specified size.
   *
   * @param size The size of the memory.
   */
  public MemoryImpl(int size) {
    this.memory = new byte[size];
    this.size = size;
    this.allocatedBlocks = new HashMap<>();
  }

  @Override
  public boolean containsBlock(int blockId) {
    return allocatedBlocks.containsKey(blockId);
  }

  @Override
  public List<Integer> blocks() {
    return new ArrayList<>(allocatedBlocks.keySet());
  }

  @Override
  public int blockDimension(int blockId) {
    return allocatedBlocks.getOrDefault(blockId, 0);
  }

  @Override
  public BlockInterval getBlockInterval(int blockId) {
    if (containsBlock(blockId)) {
      int lowAddress = calculateLowAddress(blockId);
      int highAddress = lowAddress + blockDimension(blockId) - 1;
      return new BlockInterval(lowAddress, highAddress);
    } else {
      return null;
    }
  }

  @Override
  public Set<Integer> neighboringBlocks(int blockId) {
    Set<Integer> neighbors = new HashSet<>();
    if (allocatedBlocks.containsKey(blockId)) {
      if (blockId > 0 && allocatedBlocks.containsKey(blockId - 1)) {
        neighbors.add(blockId - 1);
      }
      if (blockId < size - 1 && allocatedBlocks.containsKey(blockId + 1)) {
        neighbors.add(blockId + 1);
      }
    }
    return neighbors;
  }

  @Override
  public double fragmentation() {
    int totalFreeMemory = 0;
    int largestFreeBlock = 0;
    int currentFreeBlock = 0;

    for (byte b : memory) {
      if (b == 0) {
        totalFreeMemory++;
        currentFreeBlock++;
      } else {
        largestFreeBlock = Math.max(largestFreeBlock, currentFreeBlock);
        currentFreeBlock = 0;
      }
    }
    largestFreeBlock = Math.max(largestFreeBlock, currentFreeBlock);

    if (totalFreeMemory == 0) {
      return 0;
    }
    return (1 - ((double) largestFreeBlock / totalFreeMemory)) * 100;
  }

  @Override
  public Set<BlockInterval> freeSlots() {
    Set<BlockInterval> freeSlotIntervals = new HashSet<>();
    int startAddress = -1;
    for (int address = 0; address < size; address++) {
      if (memory[address] == 0) {
        if (startAddress == -1) {
          startAddress = address;
        }
      } else {
        if (startAddress != -1) {
          int endAddress = address - 1;
          freeSlotIntervals.add(new BlockInterval(startAddress, endAddress));
          startAddress = -1;
        }
      }
    }
    if (startAddress != -1) {
      freeSlotIntervals.add(new BlockInterval(startAddress, size - 1));
    }
    return freeSlotIntervals;
  }

  @Override
  public boolean equals(Object o) {
    /*
     * TODO -----> FOR EXCELLENT ONLY <-----
     * Replace this return statement with the method that confronts two Memory
     * objects. It is used by the tests
     * whenever AssertEquals is called and should return true only when the Memories
     * are structured exactly in
     * the same way (same dimension, blocks and disposition), regardless of the
     * Simulation they come from.
     */
    return false;
  }

  @Override
  public String toString() {
    StringBuilder retStr = new StringBuilder("Memory Size = " + size + "\n");
    if (blocks() != null) {
      for (int blockId : blocks()) {
        BlockInterval inter = getBlockInterval(blockId);
        retStr.append("(").append(inter.getLowAddress()).append("-")
            .append(inter.getHighAddress()).append(")")
            .append(" --> ").append("ID ").append(blockId).append("\n");
      }
    }
    if (freeSlots() != null) {
      for (BlockInterval bi : freeSlots()) {
        retStr.append("(").append(bi.getLowAddress()).append("-")
            .append(bi.getHighAddress()).append(")")
            .append(" --> ").append("EMPTY").append("\n");
      }
    }
    return retStr.toString();
  }

  /**
   * Allocates a block of memory with the specified ID and dimension.
   *
   * @param blockId   The ID of the block to allocate.
   * @param dimension The dimension of the block to allocate.
   */
  public void allocate(int blockId, int dimension, StrategyType strategyType) {
    if (dimension > 0) {
      int startAddress = calculateLowAddress(blockId);
      for (int i = startAddress; i < startAddress + dimension; i++) {
        memory[i] = 1;
      }
      if (strategyType == StrategyType.FIRST_FIT) {
        allocatedBlocks.put(blockId, dimension);
      } else if (strategyType == StrategyType.BEST_FIT) {
        int bestFitBlockId = -1;
        int bestFitDimension = Integer.MAX_VALUE;
        for (Map.Entry<Integer, Integer> entry : allocatedBlocks.entrySet()) {
          if (entry.getValue() >= dimension && entry.getValue() < bestFitDimension) {
            bestFitBlockId = entry.getKey();
            bestFitDimension = entry.getValue();
          }
        }
        if (bestFitBlockId != -1) {
          allocatedBlocks.remove(bestFitBlockId);
          int bestFitStartAddress = calculateLowAddress(bestFitBlockId);
          for (int i = bestFitStartAddress; i < bestFitStartAddress + bestFitDimension; i++) {
            memory[i] = 0;
          }
          allocatedBlocks.put(blockId, dimension);
          if (bestFitDimension > dimension) {
            allocatedBlocks.put(bestFitBlockId, bestFitDimension - dimension);
          }
        } else {
          allocatedBlocks.put(blockId, dimension);
        }
      } else if (strategyType == StrategyType.WORST_FIT) {
        int worstFitBlockId = -1;
        int worstFitDimension = Integer.MIN_VALUE;
        for (Map.Entry<Integer, Integer> entry : allocatedBlocks.entrySet()) {
          if (entry.getValue() >= dimension && entry.getValue() > worstFitDimension) {
            worstFitBlockId = entry.getKey();
            worstFitDimension = entry.getValue();
          }
        }
        if (worstFitBlockId != -1) {
          allocatedBlocks.remove(worstFitBlockId);
          int worstFitStartAddress = calculateLowAddress(worstFitBlockId);
          for (int i = worstFitStartAddress; i < worstFitStartAddress + worstFitDimension; i++) {
            memory[i] = 0;
          }
          allocatedBlocks.put(blockId, dimension);
          if (worstFitDimension > dimension) {
            allocatedBlocks.put(worstFitBlockId, worstFitDimension - dimension);
          }
        } else {
          allocatedBlocks.put(blockId, dimension);
        }
      }
    }
  }

  /**
   * Deallocates the block with the specified ID.
   *
   * @param blockId The ID of the block to deallocate.
   * @return True if the deallocation was successful, false otherwise.
   */
  public boolean deallocate(int blockId) {
    Integer dimension = allocatedBlocks.get(blockId);
    if (dimension == null) {
      return false;
    }
    int startAddress = calculateLowAddress(blockId);
    for (int i = startAddress; i < startAddress + dimension; i++) {
      memory[i] = 0;
    }
    allocatedBlocks.remove(blockId);
    return true;
  }

  /**
   * Compacts the memory by moving all allocated blocks to the beginning of the
   * memory.
   */
  public void compact() {
    int nextFreeBlock = 0;
    for (int i = 0; i < size; i++) {
      if (allocatedBlocks.containsKey(i)) {
        if (i != nextFreeBlock) {
          memory[nextFreeBlock] = memory[i];
          memory[i] = 0;
        }
        nextFreeBlock++;
      }
    }
    allocatedBlocks.clear();
    for (int i = 0; i < nextFreeBlock; i++) {
      allocatedBlocks.put(i, 1);
    }
  }

  private int calculateLowAddress(int blockId) {
    int lowAddress = 0;
    for (Map.Entry<Integer, Integer> entry : allocatedBlocks.entrySet()) {
      if (entry.getKey() < blockId) {
        lowAddress += entry.getValue();
      }
    }
    return lowAddress;
  }

  /**
   * Calculates the maximum amount of memory that can be allocated in a single
   * block.
   *
   * @return The maximum amount of memory that can be allocated in a single block.
   */
  public int calculateMaxAllocatableMemory() {
    int maxAllocatableMemory = 0;
    int currentFreeMemory = 0;
    for (byte b : memory) {
      if (b == 0) {
        currentFreeMemory++;
      } else {
        maxAllocatableMemory = Math.max(maxAllocatableMemory, currentFreeMemory);
        currentFreeMemory = 0;
      }
    }
    maxAllocatableMemory = Math.max(maxAllocatableMemory, currentFreeMemory);
    return maxAllocatableMemory;
  }
}
