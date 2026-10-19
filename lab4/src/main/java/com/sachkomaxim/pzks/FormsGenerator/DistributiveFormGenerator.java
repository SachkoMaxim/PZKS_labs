package com.sachkomaxim.pzks.FormsGenerator;

import com.sachkomaxim.pzks.TreeConstructor.Node.*;

import java.util.*;

public class DistributiveFormGenerator {

    /**
     * The main method that generates a list of distributive transformation steps.
     * It searches for opportunities to expand parentheses using a breadth-first search (BFS) approach,
     * and finally adds the fully expanded and simplified "flat" form of the expression.
     *
     * @param root     the root node of the abstract syntax tree (AST)
     * @param maxSteps the maximum number of unique steps to generate
     * @return a list of generated {@link FormStep} objects
     */
    public static List<FormStep> generate(AstNode root, int maxSteps) {
        List<FormStep> discovered = new ArrayList<>();
        Set<String> canonicalVisited = new HashSet<>();
        Queue<FormStep> queue = new LinkedList<>();

        FormStep initialStep = new FormStep(root, "Initial form", 0);
        queue.add(initialStep);
        canonicalVisited.add(getCanonicalForm(root));
        discovered.add(initialStep);

        int totalFound = 1;
        while (!queue.isEmpty() && totalFound <= maxSteps) {
            FormStep currentStep = queue.poll();
            int nextLevel = currentStep.level() + 1;
            List<FormStep> localTransforms = findDistributiveTransforms(currentStep.tree());

            for (FormStep step : localTransforms) {
                String canonical = getCanonicalForm(step.tree());

                if (!canonicalVisited.contains(canonical)) {
                    canonicalVisited.add(canonical);

                    FormStep nextFormStep = getNextFormStep(step, currentStep, nextLevel);
                    queue.add(nextFormStep);
                    discovered.add(nextFormStep);

                    totalFound++;
                    if (totalFound > maxSteps) break;
                }
            }
        }

        // Take the last found state or the initial expression and fully expand its brackets
        AstNode absoluteFlatTree = expandAllFully(root);

        // Flatten the resulting tree into a canonical list of terms
        List<FlatTerm> finalTerms = new ArrayList<>();
        flattenPolynomial(absoluteFlatTree, true, finalTerms);

        // Reconstruct the expression from scratch using a smart method that places + and - signs
        // between adjacent terms linearly
        if (!finalTerms.isEmpty()) {
            absoluteFlatTree = buildAddChainFromFlatTerms(finalTerms);
        }

        // Add final flat step to output list,
        int maxLevel = discovered.isEmpty() ? 1 : discovered.getLast().level() + 1;
        discovered.add(new FormStep(absoluteFlatTree, maxLevel + "D_final_flat", maxLevel));

        return discovered;
    }

    /**
     * Creates the next form step by adding information about factored-out or distributed
     * elements to the step label (marker D) and updating the mathematical level.
     *
     * @param step        the current transformation step identified
     * @param currentStep the base step from which the transformation originated
     * @param nextLevel   the newly calculated mathematical depth level of the expression
     * @return a new {@link FormStep} object with a generated letter label
     */
    private static FormStep getNextFormStep(FormStep step, FormStep currentStep, int nextLevel) {
        String currentExtracted = step.label().replace("D", "");
        String previousLetters = "";
        if (currentStep.label().contains("D") && !currentStep.label().startsWith("0")) {
            int dIdx = currentStep.label().indexOf("D");
            previousLetters = currentStep.label().substring(dIdx + 1);
        }

        String newLetters = previousLetters;
        if (!previousLetters.contains(currentExtracted)) {
            newLetters = previousLetters + currentExtracted;
        }

        String finalLabel = nextLevel + "D" + newLetters;
        return new FormStep(step.tree(), finalLabel, nextLevel);
    }

    /**
     * Recursively expands all parentheses within an expression (for multiplication and division operations),
     * transforming the expression into a fully expanded polynomial form.
     *
     * @param node the expression node in which parentheses are to be expanded
     * @return the root of the new expression tree, free of nested multiplication/division parentheses
     */
    private static AstNode expandAllFully(AstNode node) {
        if (node == null || node instanceof ValueNode) return node;

        if (node instanceof FuncNode(String funcName, int pos, AstNode left, AstNode right)) {
            return new FuncNode(funcName, pos, expandAllFully(left), expandAllFully(right));
        }

        OpNode opNode = (OpNode) node;
        AstNode leftExt = expandAllFully(opNode.left());
        AstNode rightExt = expandAllFully(opNode.right());

        if ("*".equals(opNode.op())) {
            if (leftExt instanceof OpNode lOp && ("+".equals(lOp.op()) || "-".equals(lOp.op()))) {
                AstNode t1 = expandAllFully(createMulNode(lOp.left(), rightExt, opNode.pos()));
                AstNode t2 = expandAllFully(createMulNode(lOp.right(), rightExt, opNode.pos()));
                return expandAllFully(new OpNode(lOp.op(), opNode.pos(), t1, t2));
            }
            if (rightExt instanceof OpNode rOp && ("+".equals(rOp.op()) || "-".equals(rOp.op()))) {
                AstNode t1 = expandAllFully(createMulNode(leftExt, rOp.left(), opNode.pos()));
                AstNode t2 = expandAllFully(createMulNode(leftExt, rOp.right(), opNode.pos()));
                return expandAllFully(new OpNode(rOp.op(), opNode.pos(), t1, t2));
            }
        }

        if ("/".equals(opNode.op())) {
            if (leftExt instanceof OpNode lOp && ("+".equals(lOp.op()) || "-".equals(lOp.op()))) {
                AstNode t1 = expandAllFully(new OpNode("/", opNode.pos(), lOp.left(), rightExt));
                AstNode t2 = expandAllFully(new OpNode("/", opNode.pos(), lOp.right(), opNode.right()));
                return expandAllFully(new OpNode(lOp.op(), opNode.pos(), t1, t2));
            }

            // (a / b) / c  =>  a / (b * c)
            if (leftExt instanceof OpNode lOp && "/".equals(lOp.op())) {
                AstNode complexDenominator = new OpNode("*", opNode.pos(), lOp.right(), rightExt);
                return expandAllFully(new OpNode("/", opNode.pos(), lOp.left(), complexDenominator));
            }
        }

        // - (a + b) => -a - b
        if ("-".equals(opNode.op())) {
            if (rightExt instanceof OpNode rOp && "+".equals(rOp.op())) {
                // - (a + b)  =>  (- a) - b
                AstNode t1 = expandAllFully(new OpNode("-", opNode.pos(), leftExt, rOp.left()));
                return expandAllFully(new OpNode("-", opNode.pos(), t1, rOp.right()));
            }
            if (rightExt instanceof OpNode rOp && "-".equals(rOp.op())) {
                // - (a - b)  =>  (- a) + b
                AstNode t1 = expandAllFully(new OpNode("-", opNode.pos(), leftExt, rOp.left()));
                return expandAllFully(new OpNode("+", opNode.pos(), t1, rOp.right()));
            }
        }

        return new OpNode(opNode.op(), opNode.pos(), leftExt, rightExt);
    }

    /**
     * Searches for potential single distributive transformations (a single step of expanding parentheses)
     * at the current level or recursively deeper within the expression tree.
     *
     * @param node the current expression node being analyzed
     * @return a list of identified local distributive transformation steps
     */
    private static List<FormStep> findDistributiveTransforms(AstNode node) {
        List<FormStep> results = new ArrayList<>();
        if (node == null || node instanceof ValueNode) return results;

        if (node instanceof OpNode(String op, int pos, AstNode left, AstNode right)) {

            // Multiplication processing (*)
            if ("*".equals(op)) {
                // (b + c) * d
                if (left instanceof OpNode lOp && ("+".equals(lOp.op()) || "-".equals(lOp.op()))) {
                    AstNode t1 = createMulNode(lOp.left(), right, pos);
                    AstNode t2 = createMulNode(lOp.right(), right, pos);
                    AstNode newSubTree = new OpNode(lOp.op(), pos, t1, t2);

                    String label = "D" + right.toInfixString().trim();
                    results.add(new FormStep(newSubTree, label));
                }
                // a * (b + c)
                if (right instanceof OpNode rOp && ("+".equals(rOp.op()) || "-".equals(rOp.op()))) {
                    AstNode t1 = createMulNode(left, rOp.left(), pos);
                    AstNode t2 = createMulNode(left, rOp.right(), pos);
                    AstNode newSubTree = new OpNode(rOp.op(), pos, t1, t2);

                    String label = "D" + left.toInfixString().trim();
                    results.add(new FormStep(newSubTree, label));
                }
            }

            // Division processing (/)
            if ("/".equals(op)) {
                // (1 - b) / a
                if (left instanceof OpNode lOp && ("+".equals(lOp.op()) || "-".equals(lOp.op()))) {

                    // Distribute the denominator to each term of the numerator separately
                    AstNode t1 = new OpNode("/", pos, lOp.left(), right);
                    AstNode t2 = new OpNode("/", pos, lOp.right(), right);
                    AstNode newSubTree = new OpNode(lOp.op(), pos, t1, t2);

                    String label = "D_div_" + right.toInfixString().trim();
                    results.add(new FormStep(newSubTree, label));
                }

                // (a / b) / c => a / (b * c)
                if (left instanceof OpNode lOp && "/".equals(lOp.op())) {
                    AstNode newDenominator = new OpNode("*", pos, lOp.right(), right);
                    AstNode newSubTree = new OpNode("/", pos, lOp.left(), newDenominator);

                    String label = "D_div_chain_" + right.toInfixString().trim();
                    results.add(new FormStep(newSubTree, label));
                }
            }
        }

        // Recursively descend to lower levels of the current expression tree
        if (node instanceof OpNode(String op, int pos, AstNode left, AstNode right)) {
            if (left != null) {
                for (FormStep subStep : findDistributiveTransforms(left)) {
                    results.add(new FormStep(new OpNode(op, pos, subStep.tree(), right), subStep.label()));
                }
            }
            if (right != null) {
                for (FormStep subStep : findDistributiveTransforms(right)) {
                    results.add(new FormStep(new OpNode(op, pos, left, subStep.tree()), subStep.label()));
                }
            }
        } else if (node instanceof FuncNode(String funcName, int pos, AstNode left, AstNode right)) {
            for (FormStep subStep : findDistributiveTransforms(left)) {
                results.add(new FormStep(new FuncNode(funcName, pos, subStep.tree(), right), subStep.label()));
            }
            for (FormStep subStep : findDistributiveTransforms(right)) {
                results.add(new FormStep(new FuncNode(funcName, pos, left, subStep.tree()), subStep.label()));
            }
        }
        return results;
    }

    /**
     * Creates a multiplication node, optimizing the expression if one of the operands is equal to one.
     * Prevents the creation of redundant operations such as "1 * x" or "x * 1".
     *
     * @param left  the left operand
     * @param right the right operand
     * @param pos   the position marker
     * @return an optimized expression node (or one of the operands directly)
     */
    private static AstNode createMulNode(AstNode left, AstNode right, int pos) {
        if (isOne(left)) return right;
        if (isOne(right)) return left;
        return new OpNode("*", pos, left, right);
    }

    /**
     * Checks whether the given node is a constant unit ("1", "1.0", or "1.00").
     *
     * @param node the node to check
     * @return true if the node equals one; otherwise, false
     */
    private static boolean isOne(AstNode node) {
        if (node instanceof ValueNode vn) {
            String val = vn.val().trim();
            return vn.isConst() && ("1".equals(val) || "1.0".equals(val));
        }
        return false;
    }

    /**
     * Constructs a canonical infix string representation for comparing the mathematical uniqueness of expressions.
     * Sorts polynomial terms and factors locally.
     *
     * @param node the root of the expression tree being analyzed
     * @return a unified canonical text representation of the expression
     */
    private static String getCanonicalForm(AstNode node) {
        switch (node) {
            case null -> {
                return "";
            }
            case ValueNode valueNode -> {
                String v = valueNode.val().trim();
                return "0.0".equals(v) || "0".equals(v) ? "" : v;
            }
            case FuncNode fn -> {
                return fn.funcName() + "(" + getCanonicalForm(fn.left()) + "," + getCanonicalForm(fn.right()) + ")";
            }
            default -> {
            }
        }

        OpNode opNode = (OpNode) node;

        if ("+".equals(opNode.op()) || "-".equals(opNode.op())) {
            List<FlatTerm> terms = new ArrayList<>();
            flattenPolynomial(opNode, true, terms);
            List<String> termStrings = new ArrayList<>();
            for (FlatTerm t : terms) {
                String core = getCanonicalForm(rebuildSingleTerm(t, opNode.pos()));
                if (!core.isEmpty()) {
                    termStrings.add((t.isPositive ? "+" : "-") + core);
                }
            }
            Collections.sort(termStrings);
            String res = String.join("", termStrings);
            if (res.startsWith("+")) res = res.substring(1);
            return res;
        }

        if ("*".equals(opNode.op())) {
            FlatTerm fake = new FlatTerm(true);
            flattenMulsAndDivs(opNode, fake);
            List<String> numStrings = new ArrayList<>();
            for (int i = 0; i < fake.numerators.size(); i++) {
                numStrings.add(getCanonicalForm(fake.numerators.get(i)));
            }
            Collections.sort(numStrings);
            return String.join("*", numStrings);
        }

        if ("/".equals(opNode.op())) {
            return "(" + getCanonicalForm(opNode.left()) + ")/(" + getCanonicalForm(opNode.right()) + ")";
        }

        return "(" + getCanonicalForm(opNode.left()) + ")" + opNode.op() + "(" + getCanonicalForm(opNode.right()) + ")";
    }

    /**
     * Expands a polynomial (a chain of additions/subtractions) into individual flat terms,
     * accounting for the mathematical rules regarding the distribution of minus signs.
     *
     * @param node        the current addition/subtraction operation node
     * @param currentSign the current mathematical sign preceding the subtree (true = +, false = -)
     * @param terms       an accumulator list for the resulting terms
     */
    private static void flattenPolynomial(AstNode node, boolean currentSign, List<FlatTerm> terms) {
        if (node instanceof OpNode opNode) {
            if ("+".equals(opNode.op()) || "-".equals(opNode.op())) {
                if (opNode.left() != null) flattenPolynomial(opNode.left(), currentSign, terms);
                boolean rightSign = "-".equals(opNode.op()) != currentSign;
                flattenPolynomial(opNode.right(), rightSign, terms);
                return;
            }
        }
        FlatTerm term = new FlatTerm(currentSign);
        flattenMulsAndDivs(node, term);
        terms.add(term);
    }

    /**
     * Factors an expression by distributing its elements into lists of numerators
     * and denominators for a specific flat term.
     *
     * @param node the multiplication/division operation node
     * @param term the term object into which the internal components are collected
     */
    private static void flattenMulsAndDivs(AstNode node, FlatTerm term) {
        if (node instanceof OpNode opNode) {
            if ("*".equals(opNode.op())) {
                flattenMulsAndDivs(opNode.left(), term);
                flattenMulsAndDivs(opNode.right(), term);
                return;
            } else if ("/".equals(opNode.op())) {
                flattenMulsAndDivs(opNode.left(), term);
                term.denominators.add(opNode.right());
                return;
            }
        }
        term.numerators.add(node);
    }

    /**
     * Reconstructs an individual mathematical term from a FlatTerm object back into an AST of * and / operations,
     * sorting the factors alphabetically beforehand to canonicalize the form.
     *
     * @param term a flat term object containing lists of numerators and denominators
     * @param pos  a positional marker for the tree nodes
     * @return the reconstructed AST subtree for this term
     */
    private static AstNode rebuildSingleTerm(FlatTerm term, int pos) {
        List<AstNode> filteredNumerators = createFilteredNumerators(term, pos);

        // Sort the factors alphabetically based on their infix representation for proper canonicalization
        filteredNumerators.sort(Comparator.comparing(n -> n.toInfixString().trim()));

        // Construct the multiplication chain (*)
        AstNode numTree = filteredNumerators.getFirst();
        for (int i = 1; i < filteredNumerators.size(); i++) {
            numTree = new OpNode("*", pos, numTree, filteredNumerators.get(i));
        }

        // Sequentially attach all denominators (/)
        AstNode result = numTree;
        for (int i = 0; i < term.denominators.size(); i++) {
            result = new OpNode("/", pos, result, term.denominators.get(i));
        }
        return result;
    }

    /**
     * Filters the list of a term's numerators by removing technically redundant constants "1" or "1.0",
     * so as not to overload the operation tree after expanding parentheses.
     *
     * @param term the flat term object
     * @param pos  a positional marker for generating a fallback node
     * @return a filtered list of numerator nodes
     */
    private static List<AstNode> createFilteredNumerators(FlatTerm term, int pos) {
        // Filter the numerators: remove all constants 1
        List<AstNode> filteredNumerators = new ArrayList<>();
        for (int i = 0; i < term.numerators.size(); i++) {
            AstNode node = term.numerators.get(i);
            if (node instanceof ValueNode vn) {
                String val = vn.val().trim();
                if (vn.isConst() && ("1".equals(val) || "1.0".equals(val) || "1.00".equals(val))) {
                    continue; // Skip 1, it is not needed in the multiplication chain
                }
            }
            filteredNumerators.add(node);
        }

        // Safeguard if the numerator is empty after filtering (e.g., the term consisted ONLY of a one)
        if (filteredNumerators.isEmpty()) {
            filteredNumerators.add(new ValueNode("1.0", pos, true));
        }
        return filteredNumerators;
    }

    /**
     * Assembles a linear chain of terms (OpNodes with "+" or "-") from a flat list,
     * preventing the creation of invalid or doubly nested minus signs.
     *
     * @param terms a list of processed, standalone terms
     * @return a generated, balanced linear tree of mathematical operations
     */
    private static AstNode buildAddChainFromFlatTerms(List<FlatTerm> terms) {
        if (terms == null || terms.isEmpty()) return new ValueNode("0.0", 0, true);

        List<FlatTerm> orderedTerms = new ArrayList<>();
        for (FlatTerm term : terms) {
            orderedTerms.add(term.cloneTerm());
        }

        int firstPositiveIdx = -1;
        for (int i = 0; i < orderedTerms.size(); i++) {
            if (orderedTerms.get(i).isPositive) {
                firstPositiveIdx = i;
                break;
            }
        }

        // Move the first positive term to the beginning of the chain
        if (firstPositiveIdx > 0) {
            FlatTerm posTerm = orderedTerms.remove(firstPositiveIdx);
            orderedTerms.addFirst(posTerm);
        }

        FlatTerm firstTerm = orderedTerms.getFirst();
        AstNode root = rebuildSingleTerm(firstTerm, 0);

        if (!firstTerm.isPositive) {
            root = new OpNode("-", 0, new ValueNode("0.0", 0, true), root);
        }

        // Sequentially connect all subsequent terms without creating nested minus signs
        for (int i = 1; i < orderedTerms.size(); i++) {
            FlatTerm nextTerm = orderedTerms.get(i);
            AstNode nextNode = rebuildSingleTerm(nextTerm, 0);

            if (nextTerm.isPositive) {
                root = new OpNode("+", 0, root, nextNode);
            } else {
                root = new OpNode("-", 0, root, nextNode);
            }
        }
        return root;
    }
}
