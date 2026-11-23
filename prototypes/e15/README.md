# E-15

From the repository root, after compiling the local Java rules, run:

    javac -cp build/rules-classes -d build/rules-classes prototypes/e15/E15.java
    java -cp build/rules-classes lunadust.content.E15 prototypes/e15/baseline.json prototypes/e15/eclipsed.json

The harness first pins a modifier at Embark, then performs two accepted moves. It compares light, the seeded opponent, a source change after the first move, and replay from the saved modifier and commands. Both source packs are authored fixtures, with no activation service.
