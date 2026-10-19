package com.sachkomaxim.pzks.FormsGenerator;

import com.sachkomaxim.pzks.TreeConstructor.Node.*;

import java.util.*;

public class AssociativeFormGenerator {

    /**
     * The main method that generates a list of alternative associative forms for a given expression.
     * It uses a breadth-first search (BFS) with a queue and a cache of visited forms to prevent duplicates.
     *
     * @param root     the root node of the abstract syntax tree (AST)
     * @param maxSteps the maximum number of unique forms to find
     * @return a list of {@link FormStep} objects representing the discovered transformation steps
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
            List<FormStep> localTransforms = findTransformsAtAllLevels(currentStep.tree());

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
        return discovered;
    }

    /**
     * Creates the next form step by generating a new expression label based on the history
     * of applied letter markers and the current mathematical level.
     *
     * @param step        the transformation step that was found
     * @param currentStep the base step from which the transformation was performed
     * @param nextLevel   the newly calculated mathematical depth level of the expression
     * @return a new {@link FormStep} object containing the final formatted label
     */
    private static FormStep getNextFormStep(FormStep step, FormStep currentStep, int nextLevel) {
        // Clean up technical markers
        String cleanExtracted = step.label().replace("A_div_", "").replace("A", "");

        // Retrieve the history of letters from the previous step
        String previousLetters = "";
        if (currentStep.label().contains("A")) {
            int aIdx = currentStep.label().indexOf("A");
            previousLetters = currentStep.label().substring(aIdx + 1);
        }

        // Collect the extracted elements in alphabetical order
        String newLetters = previousLetters;
        if (!previousLetters.contains(cleanExtracted)) {
            newLetters = previousLetters + cleanExtracted;
        }

        // Final label uses a strick mathematical level instead of a counter
        String finalLabel = nextLevel + "A" + newLetters;

        return new FormStep(step.tree(), finalLabel, nextLevel);
    }

    /**
     * Recursively traverses the AST, searching for potential expression transformations
     * at all nesting levels (for operators and functions).
     *
     * @param node the current tree node being analyzed
     * @return a list of local transformation steps found for this subtree
     */
    private static List<FormStep> findTransformsAtAllLevels(AstNode node) {
        List<FormStep> results = new ArrayList<>();
        if (node == null || node instanceof ValueNode) return results;

        if (node instanceof OpNode opNode) {
            if ("+".equals(opNode.op()) || "-".equals(opNode.op())) {
                List<FlatTerm> terms = new ArrayList<>();
                flattenPolynomial(opNode, true, terms);
                results.addAll(tryFactorization(terms, opNode.pos()));
            }
        }

        if (node instanceof OpNode(String op, int pos, AstNode left, AstNode right)) {
            if (left != null) {
                for (FormStep subStep : findTransformsAtAllLevels(left)) {
                    results.add(new FormStep(new OpNode(op, pos, subStep.tree(), right), subStep.label()));
                }
            }
            if (right != null) {
                for (FormStep subStep : findTransformsAtAllLevels(right)) {
                    results.add(new FormStep(new OpNode(op, pos, left, subStep.tree()), subStep.label()));
                }
            }
        } else if (node instanceof FuncNode(String funcName, int pos, AstNode left, AstNode right)) {
            for (FormStep subStep : findTransformsAtAllLevels(left)) {
                results.add(new FormStep(new FuncNode(funcName, pos, subStep.tree(), right), subStep.label()));
            }
            for (FormStep subStep : findTransformsAtAllLevels(right)) {
                results.add(new FormStep(new FuncNode(funcName, pos, left, subStep.tree()), subStep.label()));
            }
        }

        return results;
    }

    /**
     * Expands a polynomial (a chain of additions/subtractions) into a flat list of terms,
     * accounting for mathematical minus signs and zero values.
     *
     * @param node        the operation node being expanded
     * @param currentSign the current sign of the expression (true for plus, false for minus)
     * @param terms       the list in which the flattened terms are accumulated
     */
    private static void flattenPolynomial(AstNode node, boolean currentSign, List<FlatTerm> terms) {
        if (node instanceof OpNode opNode) {
            if ("+".equals(opNode.op()) || "-".equals(opNode.op())) {
                if ("-".equals(opNode.op()) && isZeroValue(opNode.left())) {
                    flattenPolynomial(opNode.right(), !currentSign, terms);
                    return;
                }
                if (opNode.left() != null) {
                    flattenPolynomial(opNode.left(), currentSign, terms);
                }
                boolean rightSign = "-".equals(opNode.op()) != currentSign;
                flattenPolynomial(opNode.right(), rightSign, terms);
                return;
            }
        }

        if (!isZeroValue(node)) {
            FlatTerm term = new FlatTerm(currentSign);
            flattenMulsAndDivs(node, term);
            terms.add(term);
        }
    }

    /**
     * Factors a single term by filling lists of numbers
     * and denominators in the object of the flat term.
     *
     * @param node the node of the expression (multiplication/division) to be analyzed
     * @param term the term object, where the numerators and denominators are distributed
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
     * Checks whether a tree node is a constant zero ("0" or "0.0").
     *
     * @param node the expression node to check
     * @return true if it is zero, otherwise false
     */
    private static boolean isZeroValue(AstNode node) {
        if (node == null) return false;
        return node instanceof ValueNode && (((ValueNode) node).isConst() &&
                ("0.0".equals(((ValueNode) node).val()) || "0".equals(((ValueNode) node).val())));
    }

    /**
     * Attempts to perform distributive factoring (extracting a common factor outside parentheses
     * or a denominator) for all possible combinations of the polynomial's terms.
     *
     * @param terms a list of the current polynomial's flat terms
     * @param pos   the marker position in the source code, used for creating new nodes
     * @return a list of transformation steps involving factored-out elements
     */
    private static List<FormStep> tryFactorization(List<FlatTerm> terms, int pos) {
        List<FormStep> output = new ArrayList<>();
        if (terms.size() < 2) return output;

        Set<String> potentialCandidates = new HashSet<>();
        for (FlatTerm term : terms) {
            for (AstNode n : term.numerators) potentialCandidates.add("*" + n.toInfixString().trim());
            for (AstNode d : term.denominators) potentialCandidates.add("/" + d.toInfixString().trim());
        }

        for (int r = 2; r <= terms.size(); r++) {
            List<List<Integer>> combinations = getCombinations(terms.size(), r);

            for (List<Integer> indices : combinations) {
                for (String candidate : potentialCandidates) {
                    boolean isDiv = candidate.startsWith("/");
                    String targetInfix = candidate.substring(1);

                    boolean allMatch = true;
                    for (Integer index : indices) {
                        int idx = index;
                        FlatTerm t = terms.get(idx);
                        boolean found = false;
                        List<AstNode> listToCheck = isDiv ? t.denominators : t.numerators;
                        for (AstNode node : listToCheck) {
                            if (node.toInfixString().trim().equals(targetInfix)) {
                                found = true;
                                break;
                            }
                        }
                        if (!found) {
                            allMatch = false;
                            break;
                        }
                    }

                    if (allMatch) {
                        AstNode factoredTree = executeExtraction(terms, indices, targetInfix, isDiv, pos);

                        // Record the base extraction marker and remove redundant brackets
                        String cleanTarget = targetInfix;
                        if (cleanTarget.startsWith("(") && cleanTarget.endsWith(")")) {
                            cleanTarget = cleanTarget.substring(1, cleanTarget.length() - 1);
                        }

                        String tempLabel = isDiv ? "A_div_" + cleanTarget : "A" + cleanTarget;
                        output.add(new FormStep(factoredTree, tempLabel));
                    }
                }
            }
        }
        return output;
    }

    /**
     * Generates all possible combinations of selecting r elements from a set of size n.
     *
     * @param n the total number of elements
     * @param r the size of the combination selection
     * @return a list containing lists of indices for each combination
     */
    private static List<List<Integer>> getCombinations(int n, int r) {
        List<List<Integer>> result = new ArrayList<>();
        generateCombinationsHelper(result, new ArrayList<>(), 0, n, r);
        return result;
    }

    /**
     * A recursive helper method for generating mathematical combinations.
     */
    private static void generateCombinationsHelper(List<List<Integer>> res, List<Integer> temp, int start, int n, int r) {
        if (temp.size() == r) {
            res.add(new ArrayList<>(temp));
            return;
        }
        for (int i = start; i < n; i++) {
            temp.add(i);
            generateCombinationsHelper(res, temp, i + 1, n, r);
            temp.removeLast();
        }
    }

    /**
     * Performs the actual mathematical factoring out of a common factor or denominator
     * and reconstructs the corresponding part of the AST (Abstract Syntax Tree).
     *
     * @param originalTerms the original list of terms in the expression
     * @param targetIndices the indices of the terms from which the element is being factored out
     * @param targetInfix   the infix string representation of the element being factored out
     * @param isDiv         true if a common denominator is being factored out (division); false if a factor is being factored out
     * @param pos           a positional marker for the tree nodes
     * @return the root of the newly modified AST subtree
     */
    private static AstNode executeExtraction(List<FlatTerm> originalTerms, List<Integer> targetIndices, String targetInfix, boolean isDiv, int pos) {
        List<FlatTerm> insideBracketTerms = new ArrayList<>();
        AstNode extractedNode = null;

        for (int idx : targetIndices) {
            FlatTerm origTerm = originalTerms.get(idx);
            FlatTerm modifiedTerm = origTerm.cloneTerm();

            List<AstNode> listToRemoveFrom = isDiv ? modifiedTerm.denominators : modifiedTerm.numerators;
            for (int i = 0; i < listToRemoveFrom.size(); i++) {
                if (listToRemoveFrom.get(i).toInfixString().trim().equals(targetInfix)) {
                    if (extractedNode == null) {
                        extractedNode = listToRemoveFrom.get(i);
                    }
                    listToRemoveFrom.remove(i);
                    break;
                }
            }
            insideBracketTerms.add(modifiedTerm);
        }

        // Check if the inner group will be negative
        boolean willBeNegativeGroup = true;
        for (FlatTerm insideBracketTerm : insideBracketTerms) {
            if (insideBracketTerm.isPositive) {
                willBeNegativeGroup = false;
                break;
            }
        }

        // Build the contents of brackets (if negative, pass pos=1 to prevent the generation of 0.0)
        AstNode bracketContent = buildAddChainFromFlatTerms(insideBracketTerms, willBeNegativeGroup ? 1 : pos);

        OpNode factoredGroup = isDiv
                ? new OpNode("/", pos, bracketContent, extractedNode)
                : new OpNode("*", pos, extractedNode, bracketContent);

        List<FlatTerm> finalPolynomial = new ArrayList<>();

        // Create a new term for the factored-out group with the correct mathematical sign
        FlatTerm factoredGroupTerm = new FlatTerm(!willBeNegativeGroup);
        if ("*".equals(factoredGroup.op()) || "/".equals(factoredGroup.op())) {
            flattenMulsAndDivs(factoredGroup, factoredGroupTerm);
        } else {
            factoredGroupTerm.numerators.add(factoredGroup);
        }
        finalPolynomial.add(factoredGroupTerm);

        for (int i = 0; i < originalTerms.size(); i++) {
            if (!targetIndices.contains(i)) {
                finalPolynomial.add(originalTerms.get(i).cloneTerm());
            }
        }

        return buildAddChainFromFlatTerms(finalPolynomial, pos);
    }

    /**
     * Constructs a sequential chain of addition/subtraction operations (OpNode with "+" or "-")
     * based on a processed list of flat terms.
     *
     * @param terms the list of terms to be assembled into a tree
     * @param pos   a positional marker for the nodes
     * @return the resulting root of the mathematical chain tree
     */
    private static AstNode buildAddChainFromFlatTerms(List<FlatTerm> terms, int pos) {
        if (terms == null || terms.isEmpty()) return new ValueNode("0.0", pos, true);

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

        // If positive, move it to the first position
        if (firstPositiveIdx > 0) {
            FlatTerm posTerm = orderedTerms.remove(firstPositiveIdx);
            orderedTerms.addFirst(posTerm);
        }

        // No positive elements [-a, -c], invert it to [a, c] and signal the term is negative
        boolean groupIsNegative = false;
        if (firstPositiveIdx == -1 && !orderedTerms.getFirst().isPositive) {
            groupIsNegative = true;
            for (FlatTerm orderedTerm : orderedTerms) {
                orderedTerm.isPositive = true;
            }
        }

        // Assemble the inner chain
        FlatTerm firstTerm = orderedTerms.getFirst();
        AstNode root = rebuildSingleTerm(firstTerm, pos);

        for (int i = 1; i < orderedTerms.size(); i++) {
            FlatTerm nextTerm = orderedTerms.get(i);
            AstNode nextNode = rebuildSingleTerm(nextTerm, pos);

            if (nextTerm.isPositive) {
                root = new OpNode("+", pos, root, nextNode);
            } else {
                root = new OpNode("-", pos, root, nextNode);
            }
        }

        // Safeguard in case the entire expression is consistently negative
        if (groupIsNegative && pos == 0) {
            return new OpNode("-", pos, new ValueNode("0.0", pos, true), root);
        }

        return root;
    }

    /**
     * Reconstructs an individual mathematical term from a FlatTerm object, converting
     * the accumulated lists of numerators and denominators back into a tree of * and / operations.
     * Factors are sorted alphabetically to ensure a canonical form.
     *
     * @param term the flat term object
     * @param pos  a positional marker for node generation
     * @return the AST for this specific term
     */
    private static AstNode rebuildSingleTerm(FlatTerm term, int pos) {
        if (term.numerators.isEmpty()) {
            term.numerators.add(new ValueNode("1.0", pos, true));
        }

        List<AstNode> sortedNums = new ArrayList<>(term.numerators);
        sortedNums.sort(Comparator.comparing(n -> n.toInfixString().trim()));
        AstNode numTree = sortedNums.getFirst();
        for (int i = 1; i < sortedNums.size(); i++) {
            numTree = new OpNode("*", pos, numTree, sortedNums.get(i));
        }
        AstNode result = numTree;
        for (int i = 0; i < term.denominators.size(); i++) {
            AstNode den = term.denominators.get(i);
            result = new OpNode("/", pos, result, den);
        }
        return result;
    }

    /**
     * Generates a canonical text string representation of an expression (a unified form).
     * Used to compare the mathematical identity of two expression trees,
     * as it sorts polynomials and factors locally.
     *
     * @param node the tree node for which the canonical form is being constructed
     * @return a sorted, cleaned canonical infix string representation of the expression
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

        // Canonicalization of addition / subtraction (of polynomials at the current level of the tree)
        if ("+".equals(opNode.op()) || "-".equals(opNode.op())) {
            List<FlatTerm> terms = new ArrayList<>();
            flattenPolynomial(opNode, true, terms);
            List<String> termStrings = new ArrayList<>();
            for (FlatTerm t : terms) {
                // Important: recursively canonicalize the internals of each term separately!
                String core = getCanonicalForm(rebuildSingleTerm(t, opNode.pos()));
                if (!core.isEmpty() && !"1.0".equals(core)) {
                    termStrings.add((t.isPositive ? "+" : "-") + core);
                }
            }
            Collections.sort(termStrings); // Sort the terms
            String res = String.join("", termStrings);
            if (res.startsWith("+")) res = res.substring(1);
            return res;
        }

        // Canonicalization of multiplication (sort factors locally within the term)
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

        // Canonicalization of division (locally sort the numerator and denominator)
        if ("/".equals(opNode.op())) {
            return "(" + getCanonicalForm(opNode.left()) + ")/(" + getCanonicalForm(opNode.right()) + ")";
        }

        return "(" + getCanonicalForm(opNode.left()) + ")" + opNode.op() + "(" + getCanonicalForm(opNode.right()) + ")";
    }
}
