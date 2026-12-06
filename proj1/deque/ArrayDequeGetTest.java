package deque;

import static org.junit.Assert.*;

public class ArrayDequeGetTest {
    public static void main(String[] args) {
        ArrayDeque<String> ad = new ArrayDeque<>();

        // 1. 测试空 Deque
        assertNull("空 Deque 的 get(0) 应该返回 null", ad.get(0));
        assertNull("空 Deque 的 get(10) 应该返回 null", ad.get(10));
        assertNull("空 Deque 的 get(-1) 应该返回 null", ad.get(-1));

        // 2. 测试单元素
        ad.addLast("A");
        assertEquals("get(0) 应该拿到 A", "A", ad.get(0));
        assertNull("get(1) 越界，应该返回 null", ad.get(1));
        assertNull("get(-1) 越界，应该返回 null", ad.get(-1));

        // 3. 测试多元素 & 环形绕圈 (重点关注这里)
        ad.addLast("B"); // 现在的逻辑顺序：A, B
        ad.addLast("C"); // 现在的逻辑顺序：A, B, C

        // 往头部加，逼迫 front 指针往回退。如果 front 一开始是 0，现在就会变成 7 (假设数组长 8)
        ad.addFirst("Z"); // 现在的逻辑顺序：Z, A, B, C

        assertEquals("get(0) 应该是 Z", "Z", ad.get(0));
        assertEquals("get(1) 应该是 A", "A", ad.get(1));
        assertEquals("get(2) 应该是 B", "B", ad.get(2));
        assertEquals("get(3) 应该是 C", "C", ad.get(3));

        // 越界检查
        assertNull("get(4) 越界，应该返回 null", ad.get(4));

        // 4. 测试不能改变 Deque (Size 应该保持 4)
        assertEquals("调用 get 不应该改变 size", 4, ad.size());

        System.out.println("✅ get 方法专项测试全部通过！");
    }
}