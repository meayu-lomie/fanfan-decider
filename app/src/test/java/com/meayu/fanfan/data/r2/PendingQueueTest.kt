package com.meayu.fanfan.data.r2

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 待重传队列契约。锁的是 0.9.13 那个真 bug：手动上传成功后用「弹队首」清状态，
 * 会把一张无关的待重传照片静默丢掉。改回按位置操作，这几条必须红。
 */
class PendingQueueTest {

    private fun photo(name: String) = PendingPhoto(
        filePath = "/data/user/0/com.meayu.fanfan/files/r2_uploads/$name.jpg",
        key = "fanfan/$name.jpg",
        size = 1024L,
        takenAtUnix = null,
        contentType = "image/jpeg",
    )

    @Test
    fun enqueue_same_photo_twice_keeps_one() {
        val a = photo("a")
        val queue = PendingQueue.enqueue(emptyList(), a)
        assertEquals(listOf(a), PendingQueue.enqueue(queue, a))
    }

    @Test
    fun dequeue_removes_only_that_photo_not_the_head() {
        val a = photo("a")
        val b = photo("b")
        // 出队的不是队首：队首 a 必须完好
        assertEquals(listOf(a), PendingQueue.dequeue(listOf(a, b), b))
    }

    @Test
    fun dequeue_missing_photo_is_noop() {
        val queue = listOf(photo("a"), photo("b"))
        assertEquals(queue, PendingQueue.dequeue(queue, photo("c")))
    }

    @Test
    fun enqueue_drops_oldest_beyond_limit() {
        var queue = emptyList<PendingPhoto>()
        (1..PendingQueue.MAX + 5).forEach { i -> queue = PendingQueue.enqueue(queue, photo("p$i")) }
        assertEquals(PendingQueue.MAX, queue.size)
        assertEquals(photo("p6"), queue.first())
        assertEquals(photo("p25"), queue.last())
    }
}
