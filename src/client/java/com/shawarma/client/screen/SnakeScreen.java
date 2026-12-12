package com.shawarma.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.shawarma.network.SnakeResultPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

public class SnakeScreen extends Screen {
	private static final int GRID = 20;
	private static final int TARGET_SCORE = 10;

	private final int timeoutTicks;
	private final Deque<Point> snake = new ArrayDeque<>();
	private final Random random = new Random();

	private Direction direction = Direction.RIGHT;
	private Point food = new Point(10, 10);
	private int score;
	private int tickCounter;
	private int age;
	private boolean finished;

	public SnakeScreen(int timeoutTicks) {
		super(Component.translatable("screen.shawarma.snake.title"));
		this.timeoutTicks = timeoutTicks;
		reset();
	}

	private void reset() {
		snake.clear();
		snake.addFirst(new Point(10, 10));
		snake.addLast(new Point(9, 10));
		snake.addLast(new Point(8, 10));
		direction = Direction.RIGHT;
		score = 0;
		tickCounter = 0;
		age = 0;
		finished = false;
		spawnFood();
	}

	private void spawnFood() {
		for (int attempt = 0; attempt < 500; attempt++) {
			Point candidate = new Point(random.nextInt(GRID), random.nextInt(GRID));
			if (!snake.contains(candidate)) {
				food = candidate;
				return;
			}
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return true;
	}

	@Override
	public void onClose() {
		finish(false);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();

		if (key == InputConstants.KEY_UP || key == InputConstants.KEY_W) {
			setDirection(Direction.UP);
			return true;
		}
		if (key == InputConstants.KEY_DOWN || key == InputConstants.KEY_S) {
			setDirection(Direction.DOWN);
			return true;
		}
		if (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_A) {
			setDirection(Direction.LEFT);
			return true;
		}
		if (key == InputConstants.KEY_RIGHT || key == InputConstants.KEY_D) {
			setDirection(Direction.RIGHT);
			return true;
		}

		return super.keyPressed(event);
	}

	private void setDirection(Direction newDirection) {
		if (!newDirection.isOpposite(direction)) {
			direction = newDirection;
		}
	}

	@Override
	public void tick() {
		if (minecraft == null) {
			return;
		}

		if (minecraft.player == null || !minecraft.player.isAlive()) {
			if (!finished) {
				finished = true;
				minecraft.setScreenAndShow(null);
			}
			return;
		}

		age++;

		if (++tickCounter >= 4) {
			tickCounter = 0;
			step();
		}
	}

	private void step() {
		if (finished) {
			return;
		}

		Point head = snake.peekFirst();
		Point next = new Point(head.x() + direction.dx, head.y() + direction.dy);

		if (next.x() < 0 || next.x() >= GRID || next.y() < 0 || next.y() >= GRID) {
			finish(false);
			return;
		}

		boolean ate = next.equals(food);
		if (!ate) {
			snake.removeLast();
		}

		if (snake.contains(next)) {
			finish(false);
			return;
		}

		snake.addFirst(next);

		if (ate) {
			score++;
			if (score >= TARGET_SCORE) {
				finish(true);
				return;
			}
			spawnFood();
		}
	}

	private void finish(boolean win) {
		if (finished) {
			return;
		}
		finished = true;

		if (ClientPlayNetworking.canSend(SnakeResultPayload.TYPE)) {
			ClientPlayNetworking.send(new SnakeResultPayload(win));
		}

		if (minecraft != null) {
			minecraft.setScreenAndShow(null);
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);

		int cell = Math.max(8, Math.min(14, (Math.min(width, height) - 100) / GRID));
		int gridSize = GRID * cell;
		int startX = (width - gridSize) / 2;
		int startY = (height - gridSize) / 2 + 20;

		graphics.fill(0, 0, width, height, 0xE0000000);
		graphics.fill(startX - 4, startY - 4, startX + gridSize + 4, startY + gridSize + 4, 0xFF202020);
		graphics.fill(startX, startY, startX + gridSize, startY + gridSize, 0xFF101010);

		drawCell(graphics, food, startX, startY, cell, 0xFFFF4040);

		boolean first = true;
		for (Point point : snake) {
			drawCell(graphics, point, startX, startY, cell, first ? 0xFF90FF90 : 0xFF40A040);
			first = false;
		}

		int secondsLeft = Math.max(0, (timeoutTicks - age) / 20);
		graphics.centeredText(font, title, width / 2, startY - 52, 0xFFFF5555);
		graphics.centeredText(
			font,
			Component.translatable("screen.shawarma.snake.score", score, TARGET_SCORE),
			width / 2,
			startY - 34,
			0xFFFFFFFF
		);
		graphics.centeredText(
			font,
			Component.translatable("screen.shawarma.snake.time", secondsLeft),
			width / 2,
			startY - 18,
			0xFFFFD700
		);
		graphics.centeredText(
			font,
			Component.translatable("screen.shawarma.snake.hint"),
			width / 2,
			startY + gridSize + 10,
			0xFFAAAAAA
		);
	}

	private static void drawCell(GuiGraphicsExtractor graphics, Point point, int startX, int startY, int cell, int color) {
		int x = startX + point.x() * cell;
		int y = startY + point.y() * cell;
		graphics.fill(x + 1, y + 1, x + cell - 1, y + cell - 1, color);
	}

	private record Point(int x, int y) {
	}

	private enum Direction {
		UP(0, -1),
		DOWN(0, 1),
		LEFT(-1, 0),
		RIGHT(1, 0);

		private final int dx;
		private final int dy;

		Direction(int dx, int dy) {
			this.dx = dx;
			this.dy = dy;
		}

		private boolean isOpposite(Direction other) {
			return dx + other.dx == 0 && dy + other.dy == 0;
		}
	}
}
