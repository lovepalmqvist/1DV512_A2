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
    return (1 - ((double) larg / tot)) * 100;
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
   * Allocates a block of memory with the specified ID and dimension.
   *
   * @param blockId   The ID of the block to allocate.
   * @param dimension The dimension of the block to allocate.
   */
  public void allocate(int blockId, int dimension, StrategyType strategyType) {
    if (dimension > 0) {
      int start = calculateLowAddress(blockId);
      for (int i = start; i < start + dimension; i++) {
        memory[i] = 1;
      }
      if (strategyType == StrategyType.FIRST_FIT) {
        allocatedBlocks.put(blockId, dimension);
      } else if (strategyType == StrategyType.BEST_FIT) {
        int bestfitId = -1;
        int bestfitdim = Integer.MAX_VALUE;
        for (Map.Entry<Integer, Integer> entry : allocatedBlocks.entrySet()) {
          if (entry.getValue() >= dimension && entry.getValue() < bestfitdim) {
            bestfitId = entry.getKey();
            bestfitdim = entry.getValue();
          }
        }
        if (bestfitId != -1) {
          allocatedBlocks.remove(bestfitId);
          int bestFitStartAddress = calculateLowAddress(bestfitId);
          for (int i = bestFitStartAddress; i < bestFitStartAddress + bestfitdim; i++) {
            memory[i] = 0;
          }
          allocatedBlocks.put(blockId, dimension);
          if (bestfitdim > dimension) {
            allocatedBlocks.put(bestfitId, bestfitdim - dimension);
          }
        } else {
          allocatedBlocks.put(blockId, dimension);
        }
      } else if (strategyType == StrategyType.WORST_FIT) {
        int worstId = -1;
        int worstDimension = Integer.MIN_VALUE;
        for (Map.Entry<Integer, Integer> entry : allocatedBlocks.entrySet()) {
          if (entry.getValue() >= dimension && entry.getValue() > worstDimension) {
            worstId = entry.getKey();
            worstDimension = entry.getValue();
          }
        }
        if (worstId != -1) {
          allocatedBlocks.remove(worstId);
          int worstStat = calculateLowAddress(worstId);
          for (int i = worstStat; i < worstStat + worstDimension; i++) {
            memory[i] = 0;
          }
          allocatedBlocks.put(blockId, dimension);
          if (worstDimension > dimension) {
            allocatedBlocks.put(worstId, worstDimension - dimension);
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
  }

  /**
   * Compacts the memory by moving all allocated blocks to the beginning of the
   * memory.
   */
  public void compact() {
    int freeBlock = 0;
    for (int i = 0; i < size; i++) {
      if (allocatedBlocks.containsKey(i)) {
        if (i != freeBlock) {
          memory[freeBlock] = memory[i];
          memory[i] = 0;
        }
        freeBlock++;
      }
    }
    allocatedBlocks.clear();
    for (int i = 0; i < freeBlock; i++) {
      allocatedBlocks.put(i, 1);
    }
  }

  private int calculateLowAddress(int blockId) {
    int low = 0;
    for (Map.Entry<Integer, Integer> entry : allocatedBlocks.entrySet()) {
      if (entry.getKey() < blockId) {
        low += entry.getValue();
      }
    }
    return low;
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
