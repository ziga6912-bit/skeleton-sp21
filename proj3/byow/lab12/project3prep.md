# Project 3 Prep

**For tessellating hexagons, one of the hardest parts is figuring out where to place each hexagon/how to easily place hexagons on screen in an algorithmic way.
After looking at your own implementation, consider the implementation provided near the end of the lab.
How did your implementation differ from the given one? What lessons can be learned from it?**

Answer:

先在屏幕中央放一个六边形，然后添加6个紧贴的六边形，最后对那6个新加的六边形的每一个都再添加6个紧贴的六边形。
之前添加的六边形可能会被覆盖，但这并不影响最后的结果，只是运行时间会更长一点。

**Can you think of an analogy between the process of tessellating hexagons and randomly generating a world using rooms and hallways?
What is the hexagon and what is the tesselation on the Project 3 side?**

Answer:

一个是密铺六边形，一个是密铺矩形

**If you were to start working on world generation, what kind of method would you think of writing first? 
Think back to the lab and the process used to eventually get to tessellating hexagons.**

Answer:

先生成矩形，然后密铺

**What distinguishes a hallway from a room? How are they similar?**

Answer:

走廊就是宽度只有1或2的房间
