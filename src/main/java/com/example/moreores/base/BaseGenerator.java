package com.example.moreores.base;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Designs a base as a list of blocks around (0, 0, 0), where y = 0 is the floor.
 * Plain Java (no Minecraft classes), so designs can be previewed outside the game.
 */
public final class BaseGenerator {
	public static final List<String> UNDERGROUND = List.of("cabin", "starter", "farm", "mine", "library", "spawner", "bunker");

	public record Pos(int x, int y, int z) { }

	/** How many numbered designs there are of each style. Numbers run 1 to 100 in this order. */
	private static final String[] STYLES = {"stash", "cabin", "starter", "farm", "mine", "library", "spawner", "bunker"};
	private static final int[] COUNTS = {20, 16, 12, 11, 10, 11, 10, 10};
	public static final int DESIGNS = 100;

	public static String styleOf(int number) {
		int last = 0;

		for (int i = 0; i < STYLES.length; i++) {
			last += COUNTS[i];
			if (number >= 1 && number <= last) return STYLES[i];
		}

		throw new IllegalArgumentException("No base number " + number);
	}

	/** The same number always gives exactly the same base. */
	public static BaseGenerator design(int number) {
		return generate(styleOf(number), number * 7919L);
	}

	/** A random design number from "stash", "cabin" or "underground". */
	public static int pickNumber(String group, Random random) {
		List<Integer> numbers = new ArrayList<>();

		for (int n = 1; n <= DESIGNS; n++) {
			String style = styleOf(n);
			if (group.equals("underground") ? UNDERGROUND.contains(style) : style.equals(group)) numbers.add(n);
		}

		return numbers.get(random.nextInt(numbers.size()));
	}

	public final Map<Pos, String> blocks = new LinkedHashMap<>();
	public final Map<Pos, String> loot = new LinkedHashMap<>();
	public final Map<Pos, String> spawners = new LinkedHashMap<>();
	private final Random r;

	private BaseGenerator(long seed) {
		r = new Random(seed);
		r.nextLong();
	}

	public static BaseGenerator generate(String kind, long seed) {
		BaseGenerator g = new BaseGenerator(seed);

		switch (kind) {
			case "stash" -> g.stash();
			case "cabin" -> g.cabin();
			case "starter" -> g.starter();
			case "farm" -> g.farm();
			case "mine" -> g.mine();
			case "library" -> g.library();
			case "spawner" -> g.spawnerDen();
			case "bunker" -> g.bunker();
			default -> throw new IllegalArgumentException("Unknown base: " + kind);
		}

		return g;
	}

	/** Where AFK people stand: free floor space near the middle. The same base always gives the same spots. */
	public List<Pos> afkSpots(int count) {
		List<Pos> free = new ArrayList<>();

		for (Map.Entry<Pos, String> e : blocks.entrySet()) {
			Pos p = e.getKey();
			if (p.y() != 1 || !e.getValue().equals("air")) continue;
			if (!"air".equals(blocks.get(new Pos(p.x(), 2, p.z())))) continue;
			String below = blocks.get(new Pos(p.x(), 0, p.z()));

			if (below != null && !below.equals("air") && !below.startsWith("water") && !below.startsWith("farmland")) free.add(p);
		}

		free.sort(Comparator.comparingInt((Pos p) -> Math.abs(p.x()) + Math.abs(p.z())).thenComparingInt(Pos::x).thenComparingInt(Pos::z));
		List<Pos> spots = new ArrayList<>();

		for (Pos p : free) {
			boolean apart = spots.stream().allMatch(s -> Math.abs(s.x() - p.x()) + Math.abs(s.z() - p.z()) >= 4);
			if (apart && spots.size() < count) spots.add(p);
		}

		return spots;
	}

	// ---------- helpers ----------

	private void set(int x, int y, int z, String state) {
		Pos p = new Pos(x, y, z);
		blocks.put(p, state);
		loot.remove(p);
		spawners.remove(p);
	}

	private String pick(String... options) {
		return options[r.nextInt(options.length)];
	}

	private int range(int min, int max) {
		return min + r.nextInt(max - min + 1);
	}

	private boolean chance(double c) {
		return r.nextDouble() < c;
	}

	private void fill(int x1, int y1, int z1, int x2, int y2, int z2, String... mix) {
		for (int x = x1; x <= x2; x++) {
			for (int y = y1; y <= y2; y++) {
				for (int z = z1; z <= z2; z++) set(x, y, z, pick(mix));
			}
		}
	}

	/** Solid floor, walls and ceiling with air inside. */
	private void room(int x1, int y1, int z1, int x2, int y2, int z2, String[] wall, String[] floor, String[] ceiling) {
		fill(x1, y1, z1, x2, y2, z2, wall);
		fill(x1 + 1, y1, z1 + 1, x2 - 1, y1, z2 - 1, floor);
		fill(x1 + 1, y2, z1 + 1, x2 - 1, y2, z2 - 1, ceiling);
		fill(x1 + 1, y1 + 1, z1 + 1, x2 - 1, y2 - 1, z2 - 1, "air");
	}

	private void chest(int x, int y, int z, String facing, String table) {
		set(x, y, z, "chest[facing=" + facing + "]");
		loot.put(new Pos(x, y, z), table);
	}

	/** Double chest running toward +z (east/west facing) or +x (north/south facing). */
	private void doubleChest(int x, int y, int z, String facing, String table) {
		boolean alongZ = facing.equals("east") || facing.equals("west");
		boolean leftFirst = facing.equals("east") || facing.equals("north");
		int x2 = alongZ ? x : x + 1;
		int z2 = alongZ ? z + 1 : z;
		set(x, y, z, "chest[facing=" + facing + ",type=" + (leftFirst ? "left" : "right") + "]");
		set(x2, y, z2, "chest[facing=" + facing + ",type=" + (leftFirst ? "right" : "left") + "]");
		loot.put(new Pos(x, y, z), table);
		loot.put(new Pos(x2, y, z2), table);
	}

	private void barrel(int x, int y, int z, String table) {
		set(x, y, z, "barrel[facing=up]");
		loot.put(new Pos(x, y, z), table);
	}

	private void shulker(int x, int y, int z, String table) {
		set(x, y, z, pick("", "red_", "blue_", "lime_", "purple_", "black_", "yellow_", "cyan_") + "shulker_box");
		loot.put(new Pos(x, y, z), table);
	}

	private void bed(int x, int y, int z) {
		String color = pick("red", "blue", "lime", "purple", "white", "cyan", "orange");
		set(x, y, z, color + "_bed[facing=south,part=foot]");
		set(x, y, z + 1, color + "_bed[facing=south,part=head]");
	}

	// ---------- the big stash (inspired by a grand storage hall) ----------

	private void stash() {
		// wall, trim, floor, aisle, pillar, leaves, light
		String[][] themes = {
				{"calcite", "diorite", "smooth_quartz", "polished_diorite", "quartz_pillar", "flowering_azalea_leaves", "lantern"},
				{"deepslate_bricks", "polished_deepslate", "deepslate_tiles", "polished_blackstone", "polished_basalt", "azalea_leaves", "lantern"},
				{"sandstone", "cut_sandstone", "smooth_sandstone", "stripped_birch_wood", "stripped_birch_log", "cherry_leaves", "lantern"},
				{"prismarine_bricks", "dark_prismarine", "smooth_quartz", "prismarine", "quartz_pillar", "mangrove_leaves", "soul_lantern"},
				{"stripped_spruce_wood", "spruce_planks", "polished_andesite", "stone_bricks", "stripped_spruce_log", "oak_leaves", "lantern"}
		};
		// the white hall from the reference picture is the most common
		String[] t = themes[chance(0.4) ? 0 : r.nextInt(themes.length)];
		String wall = t[0], trim = t[1], floor = t[2], aisle = t[3], pillar = t[4];
		String leaves = t[5] + "[persistent=true]";
		String hanging = t[6] + "[hanging=true]";
		int w = range(9, 10);
		int len = range(13, 17);
		int h = range(10, 12);
		int tiers = range(2, 3);
		int bay = range(4, 5);

		room(-w, 0, -len, w, h, len, new String[] {wall}, new String[] {floor}, new String[] {wall});
		fill(-2, 0, -len + 1, 2, 0, len - 1, aisle);

		// stepped rows of double chests
		// left wall: valuables, gear, end loot. right wall: blocks, food, redstone
		String[][] sections = {{"stash_valuables", "stash_gear", "stash_end"}, {"stash_blocks", "stash_food", "stash_redstone"}};
		int columns = (2 * len - 8) / 3 + 1;

		for (int side : new int[] {-1, 1}) {
			String facing = side < 0 ? "east" : "west";

			for (int tier = 0; tier < tiers; tier++) {
				int x = side * (w - tiers + tier);
				fill(x, 1, -len + 4, x, 1 + tier, len - 3, floor);

				for (int z = -len + 4; z <= len - 4; z += 3) {
					r.nextInt(6); // keeps the 100 designs the same as before
					int column = (z - (-len + 4)) / 3;
					doubleChest(x, 2 + tier, z, facing, sections[side < 0 ? 0 : 1][column * 3 / columns]);
				}
			}

			// leafy wall niches, pillars and lamps
			for (int z = -len + 2; z <= len - 2; z++) {
				boolean isPillar = Math.floorMod(z, bay) == 0;

				for (int y = tiers + 3; y < h - 1; y++) {
					if (isPillar) {
						set(side * (w - 1), y, z, pillar);
					} else if ((y - tiers) % 3 != 2) {
						set(side * w, y, z, leaves);
					} else {
						set(side * (w - 1), y, z, trim);
					}
				}

				if (isPillar) set(side * (w - 1), tiers + 2, z, t[6]);
				set(side * (w - 1), h - 1, z, trim);
				set(side * (w - 2), h - 1, z, "sea_lantern");
			}
		}

		// ceiling ribs and hanging glass chandeliers
		for (int z = -len + 3; z <= len - 3; z += bay) {
			fill(-w + 3, h - 1, z, w - 3, h - 1, z, trim);
			set(0, h - 1, z, "iron_chain");
			set(0, h - 2, z, "iron_chain");
			set(0, h - 3, z, hanging);

			for (int dx : new int[] {-2, 2}) {
				set(dx, h - 2, z + 1, pick("glass", "white_stained_glass", "sea_lantern"));
				set(dx / 2, h - 2, z - 1, "glass");
			}
		}

		// garden and statue at the far end
		for (int x = -w + 1; x <= w - 1; x++) {
			for (int z = len - 2; z <= len - 1; z++) {
				set(x, 0, z, "moss_block");
				if (chance(0.35)) set(x, 1, z, pick("short_grass", "azalea", "flowering_azalea", "fern"));
			}
		}

		statue(len - 1, pick("andesite", "diorite", "stone", "tuff"), pick("polished_andesite", "polished_diorite", "smooth_stone"), h);

		// entrance end: ender chest, work area and shulkers
		set(0, 1, -len + 1, "ender_chest[facing=south]");
		set(-1, 1, -len + 1, "crafting_table");
		set(1, 1, -len + 1, "anvil");

		for (int x = 3; x <= w - 2; x++) {
			shulker(x, 1, -len + 1, "stash_valuables");
			if (chance(0.7)) shulker(-x, 1, -len + 1, "stash_end");
		}
	}

	private void statue(int z, String body, String detail, int h) {
		int top = Math.min(h - 3, range(6, 8));
		set(-1, 1, z, body);
		set(1, 1, z, body);
		set(-1, 2, z, body);
		set(1, 2, z, body);
		fill(-1, 3, z, 1, top - 2, z, body, body, detail);
		fill(-1, top - 1, z, 1, top, z, detail);
		int arm = range(0, 2);

		for (int i = 2; i <= 3; i++) {
			set(-i, top - 3 + (arm == 1 ? i - 2 : 0), z, body);
			set(i, top - 3 + (arm == 2 ? 0 : i - 2), z, body);
		}
	}

	// ---------- other base designs ----------

	private void starter() {
		int w = range(3, 5);
		int d = range(3, 5);
		String[] walls = pick("a", "b").equals("a")
				? new String[] {"cobblestone", "stone", "dirt", "cobblestone"}
				: new String[] {"cobbled_deepslate", "deepslate", "tuff", "cobbled_deepslate"};
		room(-w, 0, -d, w, 4, d, walls, walls, walls);

		// rough edges, like it was dug by hand
		for (int i = 0; i < 14; i++) {
			int x = chance(0.5) ? -w : w;
			set(x, range(1, 2), range(-d + 1, d - 1), "air");
			set(x + Integer.signum(x), 1, range(-d + 1, d - 1), pick(walls));
		}

		for (Pos p : new ArrayList<>(blocks.keySet())) {
			if (Math.abs(p.x()) == w && p.y() > 0 && blocks.get(p).equals("air")) {
				fill(p.x() + Integer.signum(p.x()), p.y() - 1, p.z(), p.x() + Integer.signum(p.x()), p.y() + 1, p.z(), walls);
			}
		}

		set(-w + 1, 1, -d + 1, "crafting_table");
		set(-w + 2, 1, -d + 1, "furnace[facing=south]");
		if (chance(0.6)) set(-w + 3, 1, -d + 1, "furnace[facing=south]");
		bed(w - 1, 1, -1);
		doubleChest(-1, 1, d - 1, "north", "starter");
		if (chance(0.5)) chest(-w + 1, 1, 0, "east", "starter");
		if (chance(0.3)) shulker(w - 1, 1, d - 1, "stash_valuables");
		set(0, 3, -d + 1, "wall_torch[facing=south]");
		set(w - 1, 2, d - 2, "wall_torch[facing=west]");
	}

	private void cabin() {
		String wood = pick("oak", "spruce", "birch", "dark_oak", "cherry", "acacia", "mangrove", "jungle");
		String roof = pick("spruce", "dark_oak", "oak", "cherry", "mangrove");
		int w = range(3, 5);
		int d = range(3, 4);
		int h = range(4, 5);

		// a hollowed-out cavern to hide the house in
		String[] rock = {"stone", "stone", "cobblestone", "andesite", "tuff"};
		String[] ground = {"moss_block", "moss_block", "stone", "coarse_dirt"};
		int cw = w + 3;
		int front = -d - 4;
		int back = d + 3;
		int high = h + d + 4;
		room(-cw, 0, front, cw, high, back, rock, ground, rock);

		for (int x : new int[] {-cw + 2, cw - 2}) {
			for (int z : new int[] {front + 2, back - 2}) set(x, high - 1, z, "lantern[hanging=true]");
		}

		fill(-w, -3, -d, w, -1, d, "cobblestone", "cobblestone", "mossy_cobblestone");
		room(-w, 0, -d, w, h, d, new String[] {wood + "_planks"}, new String[] {roof + "_planks"}, new String[] {wood + "_planks"});

		for (int x : new int[] {-w, w}) {
			for (int z : new int[] {-d, d}) fill(x, 0, z, x, h, z, "stripped_" + wood + "_log");
			fill(x, 2, -1, x, 2, chance(0.5) ? 1 : 0, "glass_pane");
		}

		set(-2, 2, d, "glass_pane");
		set(2, 2, d, "glass_pane");
		set(0, 1, -d, wood + "_door[facing=south,half=lower]");
		set(0, 2, -d, wood + "_door[facing=south,half=upper]");

		if (chance(0.35)) {
			// flat lookout roof with a fence around it
			for (int x = -w; x <= w; x++) {
				set(x, h + 1, -d, wood + "_fence");
				set(x, h + 1, d, wood + "_fence");
			}

			for (int z = -d; z <= d; z++) {
				set(-w, h + 1, z, wood + "_fence");
				set(w, h + 1, z, wood + "_fence");
			}

			for (int x : new int[] {-w, w}) {
				for (int z : new int[] {-d, d}) set(x, h + 2, z, "lantern");
			}

			if (chance(0.6)) room(-1, h, -1, 1, h + 4, 1, new String[] {"cobblestone"}, new String[] {wood + "_planks"}, new String[] {roof + "_planks"});
		} else {
			// pitched roof
			for (int i = 0; i <= d + 1; i++) {
				for (int x = -w - 1; x <= w + 1; x++) {
					set(x, h + i, -d - 1 + i, roof + "_stairs[facing=south]");
					set(x, h + i, d + 1 - i, roof + "_stairs[facing=north]");
				}

				for (int z = -d + i; z <= d - i; z++) {
					set(-w, h + i, z, wood + "_planks");
					set(w, h + i, z, wood + "_planks");
				}
			}

			fill(-w - 1, h + d + 1, 0, w + 1, h + d + 1, 0, roof + "_slab");
		}

		if (chance(0.5)) {
			// front porch
			fill(-2, 0, -d - 3, 2, 0, -d - 1, wood + "_planks");
			fill(-2, 3, -d - 3, 2, 3, -d - 1, roof + "_slab");

			for (int x : new int[] {-2, 2}) fill(x, 1, -d - 3, x, 2, -d - 3, wood + "_fence");
		}

		if (chance(0.5)) {
			String brick = pick("bricks", "stone_bricks", "cobblestone", "mud_bricks");
			int cx = chance(0.5) ? w + 1 : -w - 1;
			fill(cx, 0, 1, cx, h + 3, 1, brick);
		}

		set(0, h - 1, 0, "lantern[hanging=true]");
		bed(-w + 1, 1, 0);
		set(w - 1, 1, d - 1, "crafting_table");
		set(w - 1, 1, d - 2, "furnace[facing=west]");
		doubleChest(-1, 1, d - 1, "north", "starter");

		if (chance(0.6)) {
			// hidden cellar under a trapdoor
			room(-w + 1, -5, -d + 1, w - 1, -1, d - 1, new String[] {"stone_bricks"}, new String[] {"cobblestone"}, new String[] {"stone_bricks"});
			set(w - 2, 0, -d + 2, roof + "_trapdoor[facing=south,half=top]");

			for (int y = -4; y <= -1; y++) set(w - 2, y, -d + 2, "ladder[facing=south]");

			doubleChest(-w + 2, -4, d - 2, "north", "stash_valuables");
			set(-w + 2, -2, -d + 2, "torch");
			set(-w + 2, -3, -d + 2, "barrel[facing=up]");
			loot.put(new Pos(-w + 2, -3, -d + 2), "stash_gear");
		}
	}

	private void farm() {
		int w = range(5, 8);
		int d = range(5, 8);
		String wall = pick("stone_bricks", "mud_bricks", "bricks", "spruce_planks");
		room(-w, 0, -d, w, 5, d, new String[] {wall}, new String[] {"dirt"}, new String[] {wall});
		String crop = pick("wheat[age=7]", "carrots[age=7]", "potatoes[age=7]", "beetroots[age=3]");

		for (int x = -w + 2; x <= w - 2; x++) {
			for (int z = -d + 3; z <= d - 2; z++) {
				if (Math.floorMod(x, 4) == 0) {
					set(x, 0, z, "water");
				} else {
					set(x, 0, z, "farmland[moisture=7]");
					set(x, 1, z, chance(0.85) ? crop : "air");
				}
			}
		}

		for (int x = -w + 2; x <= w - 2; x += 3) {
			for (int z = -d + 2; z <= d - 2; z += 4) set(x, 4, z, "lantern[hanging=true]");
		}

		set(-w + 1, 1, -d + 1, "composter");
		set(-w + 2, 1, -d + 1, "smoker[facing=south]");
		doubleChest(0, 1, -d + 1, "south", "farm");
		for (int z = -d + 3; z <= d - 2; z += 2) barrel(w - 1, 1, z, "farm");
		if (chance(0.5)) fill(-w + 1, 1, d - 1, -w + 1, range(1, 3), d - 1, "hay_block");
	}

	private void mine() {
		String frame = pick("oak", "spruce", "dark_oak");
		String rock = pick("stone", "deepslate", "tuff", "andesite", "granite");
		String rubble = rock.equals("deepslate") ? "cobbled_deepslate" : "cobblestone";
		int high = range(4, 5);
		room(-4, 0, -4, 4, high, 4, new String[] {rock, rock, rubble}, new String[] {frame + "_planks"}, new String[] {rock});
		set(-3, 1, -3, "blast_furnace[facing=south]");
		set(-2, 1, -3, "stonecutter[facing=south]");
		set(3, 1, -3, "crafting_table");
		barrel(3, 1, 3, "mine");
		barrel(3, 2, 3, "mine");
		doubleChest(-3, 1, 3, "north", "mine");
		set(0, high - 1, 0, "lantern[hanging=true]");
		set(0, high, 0, frame + "_planks");
		int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

		for (int[] dir : dirs) {
			if (chance(0.25) && dir[1] != -1) continue;
			int len = range(8, 13);
			int sx = -dir[1];
			int sz = dir[0];

			for (int i = 4; i <= 4 + len; i++) {
				int x = dir[0] * i;
				int z = dir[1] * i;
				set(x, 0, z, chance(0.7) ? rock : frame + "_planks");
				fill(x, 1, z, x, 2, z, "air");

				if (i % 4 == 0) {
					set(x, 3, z, frame + "_planks");
					if (i > 4) set(x, 2, z, "lantern[hanging=true]");
				}
			}

			int end = 4 + len;
			chest(dir[0] * end, 1, dir[1] * end, dir[0] > 0 ? "west" : dir[0] < 0 ? "east" : dir[1] > 0 ? "north" : "south", "mine");

			for (int i = 7; i < end; i += 5) {
				if (chance(0.5)) set(dir[0] * i + sx, 1, dir[1] * i + sz, pick("iron_ore", "gold_ore", "diamond_ore", "coal_ore"));
			}
		}
	}

	private void library() {
		int rad = range(6, 8);
		String wall = pick("stone_bricks", "polished_blackstone_bricks", "deepslate_tiles", "tuff_bricks");
		String carpet = pick("red", "blue", "purple", "green", "black") + "_carpet";
		String planks = pick("dark_oak", "spruce", "crimson", "warped") + "_planks";

		for (int x = -rad; x <= rad; x++) {
			for (int z = -rad; z <= rad; z++) {
				double dist = Math.sqrt(x * x + z * z);
				if (dist > rad + 0.3) continue;
				boolean edge = dist > rad - 1;
				set(x, 0, z, planks);
				for (int y = 1; y <= 5; y++) set(x, y, z, edge ? wall : "air");
				set(x, 6, z, wall);
				if (!edge && dist > rad - 2.2) fill(x, 1, z, x, 3, z, "bookshelf");
				else if (dist <= 2.3) set(x, 1, z, carpet);
			}
		}

		set(0, 1, 0, "enchanting_table");
		set(0, 5, 0, "lantern[hanging=true]");
		set(rad - 4, 5, 0, "lantern[hanging=true]");
		set(-rad + 4, 5, 0, "lantern[hanging=true]");
		set(3, 1, 3, "anvil");
		set(-3, 1, 3, "brewing_stand");
		set(-3, 1, -3, "grindstone[face=floor]");
		doubleChest(-1, 1, -rad + 3, "south", "library");
		chest(3, 1, -3, "west", "library");
		fill(3, 2, -3, 3, 3, -3, "air");
		if (chance(0.5)) chest(0, 1, rad - 3, "north", "stash_valuables");
	}

	private void spawnerDen() {
		int w = range(4, 7);
		int d = range(4, 7);
		int h = range(4, 6);
		String[][] themes = {
				{"cobblestone", "mossy_cobblestone"}, {"cobbled_deepslate", "deepslate_bricks"}, {"nether_bricks", "red_nether_bricks"},
				{"sandstone", "cut_sandstone"}, {"stone_bricks", "cracked_stone_bricks"}, {"tuff_bricks", "polished_tuff"}
		};
		String[] theme = themes[r.nextInt(themes.length)];
		String[] walls = {theme[0], theme[0], theme[1]};
		room(-w, 0, -d, w, h, d, walls, walls, walls);

		if (chance(0.5)) {
			// support pillars
			for (int x : new int[] {-w + 2, w - 2}) {
				for (int z : new int[] {-d + 3, d - 2}) fill(x, 1, z, x, h - 1, z, theme[1]);
			}
		}

		set(0, 1, 2, "spawner");
		spawners.put(new Pos(0, 1, 2), pick("skeleton", "zombie", "spider"));

		if (chance(0.5)) {
			fill(-1, 1, 1, 1, 1, 1, "iron_bars");
		} else {
			fill(-2, 0, 0, 2, 0, 0, "water");
		}

		set(0, 1, -d + 1, "hopper[facing=down]");
		loot.put(new Pos(0, 1, -d + 1), "spawner");
		doubleChest(1, 1, -d + 1, "south", "spawner");
		doubleChest(-2, 1, -d + 1, "south", "spawner");
		for (int y = 1; y <= range(2, 3); y++) barrel(w - 1, y, 0, "spawner");
		if (chance(0.4)) chest(-w + 1, 1, 0, "east", "stash_gear");
		set(-w + 1, 3, -1, "wall_torch[facing=east]");
		set(w - 1, 3, -1, "wall_torch[facing=west]");
		if (chance(0.5)) set(0, h - 1, -1, pick("lantern", "soul_lantern") + "[hanging=true]");
	}

	private void bunker() {
		int w = range(3, 4);
		int d = range(3, 5);
		String inside = pick("polished_blackstone_bricks", "end_stone_bricks", "purpur_block", "nether_bricks");
		fill(-w - 1, -1, -d - 1, w + 1, 5, d + 1, "obsidian", "obsidian", "obsidian", "crying_obsidian");
		room(-w, 0, -d, w, 4, d, new String[] {inside}, new String[] {inside}, new String[] {inside});
		set(0, 4, 0, "sea_lantern");
		set(0, 1, d - 1, "ender_chest[facing=north]");

		for (int z = -d + 1; z <= d - 2; z++) {
			shulker(-w + 1, 1, z, "stash_valuables");
			shulker(w - 1, 1, z, chance(0.5) ? "stash_gear" : "stash_end");
			if (chance(0.5)) shulker(-w + 1, 2, z, "stash_blocks");
		}

		bed(1, 1, -d + 1);
		set(-1, 1, -d + 1, "respawn_anchor[charges=" + range(0, 4) + "]");
		if (chance(0.6)) set(1, 1, d - 1, "netherite_block");
	}
}
