package com.example.game.physics

/**
 * Fixed-capacity zero-allocation object pool using O(1) swap-and-pop release.
 * Pre-allocates all instances upfront so gameplay loops create zero GC pressure.
 */
class ObjectPool<T>(
  val capacity: Int,
  factory: () -> T,
) {
  @Suppress("UNCHECKED_CAST")
  private val items: Array<Any?> = Array(capacity) { factory() }

  var activeCount: Int = 0
    private set

  @Suppress("UNCHECKED_CAST")
  fun acquire(): T? {
    if (activeCount >= capacity) return null
    val item = items[activeCount] as T
    activeCount++
    return item
  }

  @Suppress("UNCHECKED_CAST")
  operator fun get(index: Int): T = items[index] as T

  fun releaseAt(index: Int) {
    if (index < 0 || index >= activeCount) return
    val lastIdx = activeCount - 1
    if (index != lastIdx) {
      val tmp = items[index]
      items[index] = items[lastIdx]
      items[lastIdx] = tmp
    }
    activeCount--
  }

  fun clear() {
    activeCount = 0
  }
}
