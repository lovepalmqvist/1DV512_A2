package se.lnu.os.ht23.a2.required;


import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import se.lnu.os.ht23.a2.provided.data.BlockInterval;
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
      // Calculate the low and high addresses based on the dimensions of allocated
      // blocks
      int lowAddress = calculateLowAddress(blockId);
      int highAddress = lowAddress + blockDimension(blockId) - 1;
      return new BlockInterval(lowAddress, highAddress);
    } else {
      return null; // Block with the specified ID is not allocated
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
      if (b == 0) { // Assuming a value of 0 indicates a free memory slot
        totalFreeMemory++;
        currentFreeBlock++;
      } else {
        largestFreeBlock = Math.max(largestFreeBlock, currentFreeBlock);
        currentFreeBlock = 0;
      }
    }
    largestFreeBlock = Math.max(largestFreeBlock, currentFreeBlock);
    // Check for a free block at the end

    if (totalFreeMemory == 0) {
      return 0; // Avoid division by zero
    }

    // Calculate fragmentation as the proportion of the largest free block to the
    // total free memory
    return (1 - ((double) largestFreeBlock / totalFreeMemory)) * 100;
  }

  @Override
  public Set<BlockInterval> freeSlots() {
    Set<BlockInterval> freeSlotIntervals = new HashSet<>();

    int startAddress = -1;

    for (int address = 0; address < size; address++) {
      if (memory[address] == 0) { // Check if the memory slot is free
        if (startAddress == -1) {
          // Start a new free slot
          startAddress = address;
        }
      } else {
        // This address is allocated
        if (startAddress != -1) {
          // End the free slot and add it to the list
          int endAddress = address - 1;
          freeSlotIntervals.add(new BlockInterval(startAddress, endAddress));
          startAddress = -1;
        }
      }
    }

    // If there's a free slot at the end of memory, add it
    if (startAddress != -1) {
      freeSlotIntervals.add(new BlockInterval(startAddress, size - 1));
    }

    return freeSlotIntervals;
  }

  /*
   * @Override
   * public boolean equals(Object o) {
   * if (this == o)
   * return true;
   * if (!(o instanceof MemoryImpl))
   * return false;
   * MemoryImpl other = (MemoryImpl) o;
   * return size == other.size && allocatedBlocks.equals(other.allocatedBlocks);
   * }
   */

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
  public void allocate(int blockId, int dimension) {
    if (dimension > 0) {
      int startAddress = calculateLowAddress(blockId);

      for (int i = startAddress; i < startAddress + dimension; i++) {
        memory[i] = 1; // Mark memory as occupied
      }

      allocatedBlocks.put(blockId, dimension);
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
      return false; // Block doesn't exist
    }

    int startAddress = calculateLowAddress(blockId);

    for (int i = startAddress; i < startAddress + dimension; i++) {
      memory[i] = 0; // Mark memory as free
    }

    allocatedBlocks.remove(blockId);
    return true; // Deallocation successful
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

    // Iterate through all blocks and sum their dimensions until we reach the
    // blockId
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
    // Check for a free block at the end
    return maxAllocatableMemory;
  }
}
