package com.fumbbl.ffb.client.layout;

import javax.swing.GroupLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.util.HashSet;
import java.util.Set;

import static javax.swing.GroupLayout.DEFAULT_SIZE;
import static javax.swing.GroupLayout.PREFERRED_SIZE;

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

	private final Set<JComponent> expanding = new HashSet<>();

	JComponent expand(JComponent component) {
		expanding.add(component);
		return component;
	}

	JPanel arrange(boolean horizontal, JComponent... components) {
		JPanel panel = new JPanel();
		GroupLayout group = new GroupLayout(panel);
		panel.setLayout(group);

		GroupLayout.SequentialGroup sequence = group.createSequentialGroup();
		GroupLayout.ParallelGroup parallel = group.createParallelGroup();

		for (JComponent component : components) {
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
}