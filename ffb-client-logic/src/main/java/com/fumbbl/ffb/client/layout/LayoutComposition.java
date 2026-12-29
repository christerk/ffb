package com.fumbbl.ffb.client.layout;

import javax.swing.GroupLayout;
import java.util.HashSet;
import java.util.Set;

import java.awt.Dimension;

import static javax.swing.GroupLayout.DEFAULT_SIZE;
import static javax.swing.GroupLayout.PREFERRED_SIZE;

import com.fumbbl.ffb.client.ClientLayout;

/**
 * Builds nested rows and columns using Swing's GroupLayout.
 *
 * Reference dimensions are calculated recursively. Rows sum their
 * children's widths and take the maximum height. Columns sum their
 * children's heights and take the maximum width, unless they contain
 * the pitch, in which case the child containing it determines the width.
 *
 * Components retain their preferred size along the arrangement axis
 * unless marked to expand. Expanding components share the remaining
 * space equally, independently of their preferred size.
 *
 * Expansion applies only to the immediate parent and does not affect
 * reference dimensions. All components fill the perpendicular axis.
 *
 * Swing handles subsequent positioning and space distribution.
 */

final class LayoutComposition {

	private final Set<LayoutPanel> expanding = new HashSet<>();
	private final LayoutPanel field;

	LayoutComposition(LayoutPanel field) {
		this.field = field;
	}

	LayoutPanel expand(LayoutPanel component) {
		expanding.add(component);
		return component;
	}

	LayoutPanel arrange(boolean horizontal, LayoutPanel... components) {
		LayoutPanel panel = new LayoutPanel(layout -> referenceSize(layout, horizontal, components));
		panel.setOpaque(false);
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

	private Dimension referenceSize(ClientLayout layout, boolean horizontal, LayoutPanel[] components) {

		Dimension size = new Dimension();
		Dimension pitchBranch = null;

		for (LayoutPanel component : components) {
			Dimension child = component.referenceSize(layout);

			if (horizontal) {
				size.width += child.width;
				size.height = Math.max(size.height, child.height);
			} else {
				size.width = Math.max(size.width, child.width);
				size.height += child.height;

				// Let the pitch determine the column's reference width.
				// Wider siblings would otherwise introduce unwanted space
				// alongside the pitch, which must preserve its aspect ratio.
				if (component == field || component.isAncestorOf(field)) {
					pitchBranch = child;
				}
			}
		}

		if (pitchBranch != null) {
			size.width = pitchBranch.width;
		}

		return size;
	}

}