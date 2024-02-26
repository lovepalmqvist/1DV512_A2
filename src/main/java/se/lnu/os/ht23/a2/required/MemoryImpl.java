package se.lnu.os.ht23.a2.required;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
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
  private Map<Integer, Integer> blockStartAddresses;

  /**
   * Constructs a new MemoryImpl object with the specified size.
   *
   * @param size The size of the memory.
   */
  public MemoryImpl(int size) {
    this.memory = new byte[size];
    this.size = size;
    this.allocatedBlocks = new HashMap<>();
    this.blockStartAddresses = new HashMap<>();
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
    if (!allocatedBlocks.containsKey(blockId)) {
      return adj;
    }

    BlockInterval currentBlock = getBlockInterval(blockId);
    int currentStart = currentBlock.getLowAddress();
    int currentEnd = currentBlock.getHighAddress();

    for (int otherBlockId : allocatedBlocks.keySet()) {
      if (otherBlockId == blockId) {
        continue;
      }

      BlockInterval otherBlock = getBlockInterval(otherBlockId);
      int otherStart = otherBlock.getLowAddress();
      int otherEnd = otherBlock.getHighAddress();

      if (currentEnd + 1 == otherStart || currentStart - 1 == otherEnd) {
        adj.add(otherBlockId);
      }
    }
    return adj;
  }

  /* The old incorrect implementation of neighboringBlocks.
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
  */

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
    return (1 - ((double) larg / tot));
  }

  @Override
  public Set<BlockInterval> freeSlots() {
    Set<BlockInterval> freeInt = new LinkedHashSet<>();
    int start = -1;
    for (int i = 0; i < size; i++) {
      if (memory[i] == 0) {
        if (start == -1) {
          start = i;
        }
      } else {
        if (start != -1) {
          freeInt.add(new BlockInterval(start, i - 1));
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
    if (dim <= 0 || dim > this.size) {
      return false;
    }
    int startAddress = findStartAddress(dim, strategyType);
    if (startAddress != -1) {
      for (int i = startAddress; i < startAddress + dim; i++) {
        memory[i] = 1;
      }
      allocatedBlocks.put(blockId, dim);
      blockStartAddresses.put(blockId, startAddress);
      return true;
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
    int bestSize = (strategyType == StrategyType.BEST_FIT) ? Integer.MAX_VALUE : Integer.MIN_VALUE;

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
        if (currentSize >= dimension) {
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
    Integer dim = allocatedBlocks.get(blockId);
    if (dim == null) {
      return false;
    }
    int start = calculateLowAddress(blockId);
    if (start == -1) {
      return false;
    }
    for (int i = start; i < start + dim; i++) {
      memory[i] = 0;
    }
    allocatedBlocks.remove(blockId);
    blockStartAddresses.remove(blockId);
    return true;
  }

  /**
   * Compacts the memory.
   */
  public void compact() {
    byte[] newMemory = new byte[size];
    int nextFreeIndex = 0;
    Map<Integer, Integer> newBlockStartAddress = new HashMap<>();

    List<Integer> sortedBlockIds = new ArrayList<>(blockStartAddresses.keySet());
    sortedBlockIds.sort(Comparator.comparingInt(blockStartAddresses::get));

    for (Integer blockId : sortedBlockIds) {
      int blockSize = allocatedBlocks.get(blockId);
      System.arraycopy(memory, blockStartAddresses.get(blockId), newMemory, nextFreeIndex,
          blockSize);
      newBlockStartAddress.put(blockId, nextFreeIndex);

      Arrays.fill(memory, blockStartAddresses.get(blockId), blockStartAddresses.get(blockId)
          + blockSize, (byte) 0);

      nextFreeIndex += blockSize;
    }
    memory = newMemory;
    blockStartAddresses = newBlockStartAddress;
  }

  /**
   * Calculates the low address of the block with the specified ID.
   */
  private int calculateLowAddress(int blockId) {
    return blockStartAddresses.getOrDefault(blockId, -1);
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
