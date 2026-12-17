package com.fumbbl.ffb.client.layout;

import javax.swing.GroupLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static javax.swing.GroupLayout.DEFAULT_SIZE;
import static javax.swing.GroupLayout.PREFERRED_SIZE;

/**
 * Builds rows and columns using Swing's GroupLayout.
 * Swing handles component positioning, sizing and pixel distribution.
 *
 * Components retain their preferred size along the arrangement axis
 * unless explicitly configured to expand. Expanding components share
 * the remaining space equally.
 *
 * A nested panel containing an expanding component also expands,
 * allowing expansion behavior to propagate through the composition.
 *
 * All components fill the available space along the perpendicular axis.
 *
 * An optional horizontal fallback can absorb excess or missing width
 * when a row contains no expanding components. This accommodates
 * rounding differences without introducing gaps between components.
 *
 * Expansion rules are evaluated when the composition is constructed.
 * Subsequent resizing is handled entirely by Swing's layout manager.
 */
final class LayoutComposition {

	private final Set<JComponent> expanding = new HashSet<>();
	private JComponent horizontalFallback;

	LayoutComposition expand(JComponent... components) {
		Collections.addAll(expanding, components);
		return this;
	}

	LayoutComposition horizontalFallback(JComponent component) {
		horizontalFallback = component;
		return this;
	}

	private boolean expands(JComponent component) {
		for (JComponent candidate : expanding) {
			if (component == candidate || component.isAncestorOf(candidate)) {
				return true;
			}
		}
		return false;
	}

	JPanel arrange(boolean horizontal, JComponent... components) {
		JPanel panel = new JPanel();
		GroupLayout group = new GroupLayout(panel);
		panel.setLayout(group);

		GroupLayout.SequentialGroup sequence = group.createSequentialGroup();
		GroupLayout.ParallelGroup parallel = group.createParallelGroup();

		boolean hasExpandingComponent = Arrays.stream(components).anyMatch(this::expands);

		for (JComponent component : components) {
			if (expands(component)) {
				sequence.addComponent(component, 0, 0, Short.MAX_VALUE);
			} else if (horizontal && component == horizontalFallback && !hasExpandingComponent) {
				sequence.addComponent(component, 0, DEFAULT_SIZE, Short.MAX_VALUE);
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