package deque;

import java.util.ArrayList;
import java.util.Random;
import java.util.Objects;

import static org.junit.Assert.assertEquals;

public class ArrayDequeRandomTest {

    public static void main(String[] args) {
        // 1. 初始化你的 ArrayDeque 和 标准答案 ArrayList
        ArrayDeque<Integer> ad = new ArrayDeque<>();
        ArrayList<Integer> list = new ArrayList<>();
        Random rand = new Random(12345); // 传入种子，方便复现 bug。测试可以写死，也可以不写

        int N = 100000; // 测试 10 万次操作，基本上能测出所有死角和 bug

        // 2. 开始随机化测试循环
        for (int i = 0; i < N; i++) {
            // 生成 0 到 4 的随机操作指令
            int op = rand.nextInt(5);
            // 生成 0 到 99 的随机数值
            int val = rand.nextInt(100);

            // 分情况执行操作
            if (op == 0) {
                // 添加元素到头部
                ad.addFirst(val);
                list.add(0, val);
            } else if (op == 1) {
                // 添加元素到尾部
                ad.addLast(val);
                list.add(val);
            } else if (op == 2 && !list.isEmpty()) {
                // 从头部移除 (只有 list 不为空时才操作，防止报错)
                Integer expected = list.remove(0);
                Integer actual = ad.removeFirst();
                assertEquals("removeFirst 返回值错误", expected, actual);
            } else if (op == 3 && !list.isEmpty()) {
                // 从尾部移除
                Integer expected = list.remove(list.size() - 1);
                Integer actual = ad.removeLast();
                assertEquals("removeLast 返回值错误", expected, actual);
            } else if (op == 4 && !list.isEmpty()) {
                // 随机获取一个索引的元素
                int index = rand.nextInt(list.size());
                Integer expected = list.get(index);
                Integer actual = ad.get(index);
                assertEquals("get 返回值错误，索引: " + index, expected, actual);
            }

            // 3. 每一次操作后，必须对比一下大小
            assertEquals("size 不一致", list.size(), ad.size());

            // 可选：用循环比一下每一个元素是否都一致（极其耗时，但最严格）
            // 如果测试一直失败找不到原因，把这层循环打开
            /*
            for (int j = 0; j < list.size(); j++) {
                assertEquals("第 " + j + " 个元素不一致", list.get(j), ad.get(j));
            }
            */
        }

        System.out.println("🎉 随机化测试完美通过！你的 ArrayDeque 是无敌的！");
    }
}