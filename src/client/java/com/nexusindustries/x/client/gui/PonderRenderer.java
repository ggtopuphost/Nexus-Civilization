package com.nexusindustries.x.client.gui;

import com.nexusindustries.x.engine.manual.ManualCatalog;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.util.List;

/**
 * Create-inspired original animated visual Ponder renderer for MC 26.2 GuiGraphicsExtractor.
 * Uses pure Blaze3D-safe 2D GUI primitives (no raw OpenGL calls).
 */
public final class PonderRenderer {
	private PonderRenderer() {}

	public static void render(GuiGraphicsExtractor g, Font font, ManualCatalog.PonderFrame frame,
							  int x, int y, int width, int height, double timeSec, boolean playing) {
		double t = playing ? timeSec : 0.0;
		// Dark blueprint canvas background
		g.fill(x, y, x + width, y + height, 0xFF0A1220);
		g.outline(x, y, width, height, 0xFF1E3A5F);

		// Subtle blueprint grid
		for (int gx = x + 16; gx < x + width; gx += 16) {
			g.verticalLine(gx, y + 1, y + height - 2, 0x1838BDF8);
		}
		for (int gy = y + 16; gy < y + height; gy += 16) {
			g.horizontalLine(x + 1, x + width - 2, gy, 0x1838BDF8);
		}

		// Header strip
		g.fill(x + 1, y + 1, x + width - 1, y + 16, 0xCC0F1E33);
		g.text(font, "PONDER • " + frame.label(), x + 6, y + 5, frame.accentColor());

		// Draw connected animated node pipeline
		List<String> nodes = frame.nodes();
		int count = Math.max(1, nodes.size());
		int marginX = 24;
		int usableW = Math.max(60, width - marginX * 2);
		int cy = y + (height / 2) + 2;
		int stepX = count == 1 ? 0 : usableW / (count - 1);

		// Connecting conduit + animated pulse
		for (int i = 0; i < count - 1; i++) {
			int x1 = x + marginX + i * stepX;
			int x2 = x + marginX + (i + 1) * stepX;
			g.fill(x1, cy - 2, x2, cy + 2, 0xFF1E293B);
			g.horizontalLine(x1, x2, cy, frame.accentColor());

			// Animated flow pulse dot
			double phase = (t * 0.9 + i * 0.35) % 1.0;
			int px = x1 + (int) ((x2 - x1) * phase);
			int pulseColor = switch (frame.mode()) {
				case "power" -> 0xFF7DD3FC;
				case "fluid" -> 0xFF67E8F9;
				case "item" -> 0xFF6EE7B7;
				case "reactor" -> 0xFFFB7185;
				case "space" -> 0xFF22D3EE;
				case "logic" -> 0xFFA5B4FC;
				case "robot" -> 0xFFF9A8D4;
				case "blueprint" -> 0xFFD8B4FE;
				default -> 0xFFFCD34D;
			};
			g.fill(px - 3, cy - 3, px + 3, cy + 3, pulseColor);
		}

		// Render each node with mode-specific motion indicator
		for (int i = 0; i < count; i++) {
			int nx = x + marginX + (count == 1 ? usableW / 2 : i * stepX);
			int boxW = 46;
			int boxH = 26;
			g.fill(nx - boxW / 2, cy - boxH / 2, nx + boxW / 2, cy + boxH / 2, 0xFF12233B);
			g.outline(nx - boxW / 2, cy - boxH / 2, boxW, boxH, frame.accentColor());

			if (frame.mode().equals("rotation")) {
				// Rotating gear spoke indicator inside/above node
				double ang = t * 2.8 * (i % 2 == 0 ? 1 : -1);
				int gx = nx + (int) (Math.cos(ang) * 7);
				int gy = cy - 19 + (int) (Math.sin(ang) * 5);
				g.outline(nx - 6, cy - 25, 12, 12, 0xFFF59E0B);
				g.fill(gx - 1, gy - 1, gx + 1, gy + 1, 0xFFFDE68A);
			} else if (frame.mode().equals("reactor") && i == 1) {
				// Pulsing thermal core ring
				int pulse = (int) (Math.sin(t * 4.0) * 2);
				g.outline(nx - 10 - pulse, cy - 18 - pulse, 20 + pulse * 2, 10 + pulse * 2, 0xFFF43F5E);
			} else if (frame.mode().equals("space") && i == 1) {
				// Ascending rocket marker
				int lift = (int) ((t * 10) % 10);
				g.fill(nx - 2, cy - 18 - lift, nx + 2, cy - 13 - lift, 0xFF38BDF8);
			}

			String label = nodes.get(i);
			if (label.length() > 7) {
				label = label.substring(0, 7);
			}
			int tw = font.width(label);
			g.text(font, label, nx - tw / 2, cy - 4, 0xFFF8FAFC);
		}

		// Footer caption
		String detail = frame.detail();
		if (detail.length() > 64) {
			detail = detail.substring(0, 61) + "...";
		}
		g.text(font, detail, x + 6, y + height - 12, 0xFFCBD5E1);
	}
}
