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
    if (size <= 0) {
      throw new IllegalArgumentException("Memory size must be positive.");
    }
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
    return allocatedBlocks.getOrDefault(blockId, -1);
  }

  @Override
  public BlockInterval getBlockInterval(int blockId) {
    if (containsBlock(blockId)) {
      int low = calculateLowAddress(blockId);
      int high = low + blockDimension(blockId) - 1;
      return new BlockInterval(low, high);
    } else {
      return null;
    }
  }

  @Override
  public Set<Integer> neighboringBlocks(int blockId) {
    Set<Integer> adj = new HashSet<>();
    if (allocatedBlocks.containsKey(blockId)) {
      if (blockId > 0 && allocatedBlocks.containsKey(blockId - 1)) {
        adj.add(blockId - 1);
      }
      if (blockId < size - 1 && allocatedBlocks.containsKey(blockId + 1)) {
        adj.add(blockId + 1);
      }
    }
    return adj;
  }

  @Override
  public double fragmentation() {
    int tot = 0;
    int larg = 0;
    int curr = 0;

    for (byte b : memory) {
      if (b == 0) {
        tot++;
        curr++;
      } else {
        larg = Math.max(larg, curr);
        curr = 0;
      }
    }
    larg = Math.max(larg, curr);

    if (tot == 0) {
      return 0;
    }
    return (1 - ((double) larg / tot)) * 100; //Returns the fragmentation in percentage.
    // Unsure whether this is necessary as test works with or without it being percentage. 
    // If not percentage, then just return 1 - ((double) larg / tot);.
  }

  @Override
  public Set<BlockInterval> freeSlots() {
    Set<BlockInterval> freeInt = new HashSet<>();
    int start = -1;
    for (int address = 0; address < size; address++) {
      if (memory[address] == 0) {
        if (start == -1) {
          start = address;
        }
      } else {
        if (start != -1) {
          int end = address - 1;
          freeInt.add(new BlockInterval(start, end));
          start = -1;
        }
      }
    }
    if (start != -1) {
      freeInt.add(new BlockInterval(start, size - 1));
    }
    return freeInt;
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
    StringBuilder str = new StringBuilder("Memory Size = " + size + "\n");
    if (blocks() != null) {
      for (int blockId : blocks()) {
        BlockInterval inter = getBlockInterval(blockId);
        str.append("(").append(inter.getLowAddress()).append("-")
            .append(inter.getHighAddress()).append(")")
            .append(" --> ").append("ID ").append(blockId).append("\n");
      }
    }
    if (freeSlots() != null) {
      for (BlockInterval bi : freeSlots()) {
        str.append("(").append(bi.getLowAddress()).append("-")
            .append(bi.getHighAddress()).append(")")
            .append(" --> ").append("EMPTY").append("\n");
      }
    }
    return str.toString();
  }

  /**
   * Allocates a block of the specified dimension with the specified ID.
   *
   * @param blockId      The ID of the block to allocate.
   * @param dim          The dimension of the block to allocate.
   * @param strategyType The strategy to use for the allocation.
   */
  public boolean allocate(int blockId, int dim, StrategyType strategyType) {
    if (dim <= 0 || dim > this.size || calculateMaxAllocatableMemory() < dim) {
      return false;
    }
    int startAddress = findStartAddress(dim, strategyType);
    if (startAddress != -1) {
      try {
        for (int i = startAddress; i < startAddress + dim; i++) {
          memory[i] = 1;
        }
        allocatedBlocks.put(blockId, dim);
        return true;
      } catch (Exception e) {
        // Handle any exceptions that may occur during allocation
        return false;
      }
    }
    return false;
  }

  /**
   * Finds the start address of a block with the specified dimension based on the
   * strategy type.
   *
   * @param dimension    The dimension of the block to find the start address of.
   * @param strategyType The strategy to use for the allocation.
   * @return The start address of the block, if not found -1.
   */
  private int findStartAddress(int dimension, StrategyType strategyType) {
    int bestStart = -1;
    int bestSize;
    if (strategyType == StrategyType.BEST_FIT) {
      bestSize = Integer.MAX_VALUE;
    } else {
      bestSize = Integer.MIN_VALUE;
    }

    int currentStart = -1;
    int currentSize = 0;
    for (int i = 0; i < size; i++) {
      if (memory[i] == 0) {
        if (currentStart == -1) {
          currentStart = i;
        }
        currentSize++;
      }
      if (i == size - 1 || memory[i] == 1) {
        if (currentStart != -1 && currentSize >= dimension) {
          if (strategyType == StrategyType.FIRST_FIT) {
            return currentStart;
          } else if (strategyType == StrategyType.BEST_FIT && currentSize < bestSize) {
            bestStart = currentStart;
            bestSize = currentSize;
          } else if (strategyType == StrategyType.WORST_FIT && currentSize > bestSize) {
            bestStart = currentStart;
            bestSize = currentSize;
          }
        }
        currentStart = -1;
        currentSize = 0;
      }
    }
    return bestStart;
  }

  /**
   * Deallocates the block with the specified ID.
   *
   * @param blockId The ID of the block to deallocate.
   * @return True if the deallocation was successful, if not false.
   */
  public boolean deallocate(int blockId) {
    try {
      Integer dim = allocatedBlocks.get(blockId);
      if (dim == null) {
        return false;
      }
      int start = calculateLowAddress(blockId);
      for (int i = start; i < start + dim; i++) {
        memory[i] = 0;
      }
      allocatedBlocks.remove(blockId);
      return true;
    } catch (Exception e) {
      // Handle any exceptions that may occur during deallocation
      return false;
    }
  }

  /**
   * Compacts the memory.
   */
  public void compact() {
    try {
      byte[] newMemory = new byte[size];
      int nextFreeIndex = 0;
      Map<Integer, Integer> newAllocatedBlocks = new HashMap<>();
      for (Integer blockId : allocatedBlocks.keySet()) {
        int blockSize = allocatedBlocks.get(blockId);
        System.arraycopy(memory, calculateLowAddress(blockId), newMemory, nextFreeIndex, blockSize);
        newAllocatedBlocks.put(blockId, blockSize);
        nextFreeIndex += blockSize;
      }
      memory = newMemory;
      allocatedBlocks = newAllocatedBlocks;
    } catch (Exception e) {
      // Handle any exceptions that may occur during compacting
    }
  }

  /**
   * Calculates the low address of the block with the specified ID.
   *
   * @param blockId The ID of the block to calculate the low address of.
   * @return The low address of the block, if not found -1.
   */
  private int calculateLowAddress(int blockId) {
    if (size == 0) {
      return -1;
    }
    int address = 0;
    for (int i = 0; i < size; i++) {
      if (memory[i] == 1) {
        for (Map.Entry<Integer, Integer> entry : allocatedBlocks.entrySet()) {
          if (entry.getKey() != blockId && entry.getValue() + address > i) {
            address += entry.getValue();
            break;
          } else if (entry.getKey() == blockId) {
            return address;
          }
        }
      }
    }
    return -1;
  }

  /**
   * Calculates the maximum amount of memory that can be allocated in a single
   * block.
   *
   * @return The maximum amount of memory that can be allocated in a single block.
   */
  public int calculateMaxAllocatableMemory() {
    int max = 0;
    int curr = 0;
    for (byte b : memory) {
      if (b == 0) {
        curr++;
      } else {
        max = Math.max(max, curr);
        curr = 0;
      }
    }
    max = Math.max(max, curr);
    return max;
  }
}
