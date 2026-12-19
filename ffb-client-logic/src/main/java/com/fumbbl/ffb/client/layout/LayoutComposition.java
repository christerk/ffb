package com.fumbbl.ffb.client.layout;

import javax.swing.GroupLayout;
import java.util.HashSet;
import java.util.Set;

import java.awt.Dimension;

import static javax.swing.GroupLayout.DEFAULT_SIZE;
import static javax.swing.GroupLayout.PREFERRED_SIZE;

import com.fumbbl.ffb.client.ClientLayout;

/**
 * Builds rows and columns using Swing's GroupLayout.
 *
 * Components retain their preferred size along the arrangement axis
 * unless explicitly marked to expand. Expanding components share
 * the remaining space equally.
 *
 * Expanding components deliberately use a preferred size of zero
 * along the arrangement axis so their contents, such as log and chat
 * messages, cannot influence space distribution.
 *
 * Expansion applies only to the immediate parent. The instruction
 * is consumed when constructing the row or column, allowing nested
 * groups to define their expansion independently.
 *
 * All components fill the available space along the perpendicular axis.
 *
 * Subsequent resizing is handled by Swing's layout manager.
 */

final class LayoutComposition {

	private final Set<LayoutPanel> expanding = new HashSet<>();

	LayoutPanel expand(LayoutPanel component) {
		expanding.add(component);
		return component;
	}

	LayoutPanel arrange(boolean horizontal, LayoutPanel... components) {
		LayoutPanel panel = new LayoutPanel(layout -> referenceSize(layout, horizontal, components),
				(layout, guiScale, pitchFactor) -> scaledWidth(layout, guiScale, pitchFactor, horizontal, components));
		GroupLayout group = new GroupLayout(panel);
		panel.setLayout(group);

		GroupLayout.SequentialGroup sequence = group.createSequentialGroup();
		GroupLayout.ParallelGroup parallel = group.createParallelGroup();

		for (LayoutPanel component : components) {
			if (expanding.remove(component)) {
				sequence.addComponent(component, 0, 0, Short.MAX_VALUE);
			} else {
				sequence.addComponent(component, PREFERRED_SIZE, DEFAULT_SIZE, PREFERRED_SIZE);
			}

			parallel.addComponent(component, 0, DEFAULT_SIZE, Short.MAX_VALUE);
		}

		group.setHorizontalGroup(horizontal ? sequence : parallel);
		group.setVerticalGroup(horizontal ? parallel : sequence);

		return panel;
	}

	private static Dimension referenceSize(ClientLayout layout, boolean horizontal, LayoutPanel[] components) {

		Dimension size = new Dimension();

		for (LayoutPanel component : components) {
			Dimension child = component.referenceSize(layout);

			if (horizontal) {
				size.width += child.width;
				size.height = Math.max(size.height, child.height);
			} else {
				size.width = Math.max(size.width, child.width);
				size.height += child.height;
			}
		}

		return size;
	}

	private static double scaledWidth(ClientLayout layout, double guiScale, double pitchFactor, boolean horizontal,
			LayoutPanel[] components) {

		double width = 0;

		for (LayoutPanel component : components) {
			double child = component.scaledWidth(layout, guiScale, pitchFactor);
			width = horizontal ? width + child : Math.max(width, child);
		}

		return width;
	}
}