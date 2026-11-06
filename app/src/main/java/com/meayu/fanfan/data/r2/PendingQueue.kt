package com.meayu.fanfan.data.r2

/**
 * 待重传队列的纯逻辑，可 JVM 单测。
 *
 * 队列**按对象**（data class 结构相等）增删，不按位置。「弹出队首」这种语义在这里刻意不存在：
 * 手动上传成功时那张照片很可能根本没进过队列，此时弹队首只会静默丢掉一整条无关的待重传记录，
 * 那张照片就再也补传不上去了。0.9.13 修的就是这个。
 */
object PendingQueue {

    /** 上限：超了挤掉最旧的，保留最新。 */
    const val MAX = 20

    /** 幂等入队：同一张照片重复入队不产生副本（重试失败会再入队一次）。 */
    fun enqueue(queue: List<PendingPhoto>, photo: PendingPhoto): List<PendingPhoto> {
        if (photo in queue) return queue
        return (queue + photo).takeLast(MAX)
    }

    /** 按对象出队；不在队列里时原样返回，不影响任何其他条目。 */
    fun dequeue(queue: List<PendingPhoto>, photo: PendingPhoto): List<PendingPhoto> {
        if (photo !in queue) return queue
        return queue - photo
    }
}
