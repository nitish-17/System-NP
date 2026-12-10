package com.np.process.domain.mind

// State: state/mind-journal.md#3-capabilities
object BuiltInPhilosophyGuide {
    val themes: List<String> =
        listOf(
            "Starting Friction, Inertia & Overwhelm",
            "Overthinking, Overplanning & Complexity",
            "Pressure, Anxiety & Self-Attack",
            "Getting Derailed & Losing Momentum",
            "Relationships & Expectations",
        )

    val presets: List<PhilosophyPreset> =
        listOf(
            PhilosophyPreset(
                id = "overwhelmed_big_picture",
                theme = themes[0],
                title = "Overwhelmed by the Big Picture",
                points =
                    listOf(
                        "You are looking at the massive final goal all at once. This triggers a mental freeze and overwhelming fear.",
                        "Human brains aren't built to hold the whole mountain in view while taking the first step. Freezing is a natural reaction, not a personal flaw.",
                        "Shrink your focus down to the single most immediate action. Make it so small and concrete that it feels almost silly.",
                        "Hide everything else. Block the grand goal from your mind so 100% of your attention goes to the one thing right in front of you.",
                    ),
            ),
            PhilosophyPreset(
                id = "waiting_to_feel_ready",
                theme = themes[0],
                title = "Waiting to Feel Ready",
                points =
                    listOf(
                        "You are doing nothing right now because you are waiting to feel motivated or confident before you move.",
                        "When you are stuck, your brain insists you must feel ready first. But sitting still only gives dread more room to grow.",
                        "Action comes before motivation, not the other way around. You create momentum by moving, like push-starting a heavy car.",
                        "Stop trying to feel inspired. Just move your hands for two minutes on the easiest part and let your mood catch up later.",
                    ),
            ),
            PhilosophyPreset(
                id = "paralyzed_by_uncertainty",
                theme = themes[0],
                title = "Paralyzed by Uncertainty",
                points =
                    listOf(
                        "You are avoiding the start because you don't know the exact steps, and that uncertainty makes you anxious.",
                        "When confusion hits, your mind jumps from 'I am stuck' to 'what is wrong with me?'. You are not incapable; the path is just blurry.",
                        "You do not need to see the whole staircase to take the first step. Confusion is not a stop sign—it just means your first job is exploring, not finishing.",
                        "Stop demanding a complete plan right now. Make your next step simply figuring out the very first question you need to answer.",
                    ),
            ),
            PhilosophyPreset(
                id = "judging_clumsy_start",
                theme = themes[0],
                title = "Judging a Clumsy Start",
                points =
                    listOf(
                        "You feel the natural awkwardness of starting something new and mistake it as proof that you are not capable.",
                        "Doing unfamiliar things creates real physical and mental discomfort. That is simply how human brains react to new territory.",
                        "The beginning phase is always clumsy. It is just cold gears turning, not proof that you are broken.",
                        "Give yourself permission to do this poorly at first. Discomfort is just the price you pay to build new pathways in your brain.",
                    ),
            ),
            PhilosophyPreset(
                id = "spinning_in_overthinking",
                theme = themes[1],
                title = "Spinning in Overthinking",
                points =
                    listOf(
                        "You are trying to solve the whole problem in your head before taking a single action, leaving you drained and anxious.",
                        "Overthinking feels safe because your mind is trying to prevent mistakes. But thinking without acting only feeds anxiety with endless 'what-ifs'.",
                        "You cannot think your way out of an action problem. One messy step in the real world teaches you more than hours of rehearsing in your head.",
                        "Step out of the mental rehearsal. Pick one small piece of reality you can touch or test right now, even without the full picture.",
                    ),
            ),
            PhilosophyPreset(
                id = "overplanning_to_avoid_work",
                theme = themes[1],
                title = "Overplanning to Avoid Work",
                points =
                    listOf(
                        "You are endlessly organizing and tweaking plans as a safe way to avoid the discomfort of real work.",
                        "Planning feels like progress without the risk of failure. It is a natural hiding spot when a task feels too heavy.",
                        "A system is a tool to push you into action, not the work itself. If maintaining the plan costs more energy than the task, it is a parasite.",
                        "Stop organizing and close the plan. Use a bare-bones setup and jump straight into real-world action.",
                    ),
            ),
            PhilosophyPreset(
                id = "getting_lost_in_complexity",
                theme = themes[1],
                title = "Getting Lost in Complexity",
                points =
                    listOf(
                        "You are letting a task blow up into a tangled web of extra details, side problems, and perfectionism.",
                        "Once you start, an anxious mind naturally chases every loose thread until you feel buried under your own project.",
                        "Complexity is often fear dressed up as hard work. A basic version finished in the real world beats a complex masterpiece that stays stuck.",
                        "Strip away the extras. What is the simplest, most bare-bones version of this task that still counts as progress? Do only that part now.",
                    ),
            ),
            PhilosophyPreset(
                id = "seeking_worth_through_work",
                theme = themes[2],
                title = "Seeking Worth Through Work",
                points =
                    listOf(
                        "You are treating everyday tasks as auditions for your self-worth, causing exhaustion and anxiety.",
                        "When your identity is tied to your output, every ordinary task feels like a high-stakes test. A slow day makes you feel worthless.",
                        "Your value as a person is already settled. You cannot earn it by working harder or lose it by making mistakes. Accepting this ends the cycle.",
                        "Separate who you are from what you are doing. Approach this next step as just a practical task, not a verdict on your worth.",
                    ),
            ),
            PhilosophyPreset(
                id = "demanding_guaranteed_outcomes",
                theme = themes[2],
                title = "Demanding Guaranteed Outcomes",
                points =
                    listOf(
                        "You are turning goals into rigid contracts. This makes any delay or struggle feel like a personal failure.",
                        "Point yourself in a direction. Do not sign a contract with the future.",
                        "A direction cannot be broken; a contract can. Friction in a direction is just part of the walk. Friction in a contract feels like failure.",
                        "The win is honest contact with reality right now. You cannot control external outcomes, so focus only on the actions your hands can do today.",
                    ),
            ),
            PhilosophyPreset(
                id = "freezing_under_self_attack",
                theme = themes[2],
                title = "Freezing Under Self-Attack",
                points =
                    listOf(
                        "You are ruthlessly attacking yourself for being stuck. This burns up the mental space you need to actually solve the problem.",
                        "You are not avoiding the work; you are bracing for self-criticism. Freezing is not laziness—it is how the mind reacts when it is under attack.",
                        "Self-criticism eats your energy. The second you stop, that space frees up for problem-solving. Self-compassion just means stopping the internal beating.",
                        "Calming thoughts do not magically fix everything, but dropping the self-attack settles you down enough to take the very next step.",
                    ),
            ),
            PhilosophyPreset(
                id = "all_or_nothing_spiral",
                theme = themes[3],
                title = "The All-or-Nothing Spiral",
                points =
                    listOf(
                        "You are letting one mistake convince you that the whole day is ruined, turning a minor slip into a downward spiral.",
                        "When a plan breaks, your mind says, 'I already messed up today, so why bother?' That reaction wastes far more time than the slip itself.",
                        "Consistency is not 'never slipping.' It is noticing when you slip and returning to the work without drama.",
                        "The quiet return is the exact rep that builds stronger habits. Let go of the lost time and focus only on winning the next ten minutes.",
                    ),
            ),
            PhilosophyPreset(
                id = "relying_on_raw_willpower",
                theme = themes[3],
                title = "Relying on Raw Willpower",
                points =
                    listOf(
                        "You are relying totally on raw willpower and memory to get things done, rather than using a simple tool.",
                        "Willpower and memory are small fuel tanks that always run out. Losing steam when trying to hold everything in your head is completely normal.",
                        "Use simple external tools—a quick note, a checklist, or a timer—to hold your memory and keep you on track.",
                        "Stop trying to carry everything in your head. Write down the single next step right now. Let your mind do the work, not remember it.",
                    ),
            ),
            PhilosophyPreset(
                id = "treating_rest_as_laziness",
                theme = themes[3],
                title = "Treating Rest as Laziness",
                points =
                    listOf(
                        "You are treating rest as laziness. Constantly straining your body and mind guarantees an eventual crash.",
                        "Constantly pushing yourself keeps your body in a strained state. This drains the very focus you are trying to keep.",
                        "A system without balance collapses. Taking a break is not laziness; it is maintenance.",
                        "Be honest about your fuel tank right now. Either take a deliberate, guilt-free break to recharge, or shrink your next step to match your actual energy.",
                    ),
            ),
            PhilosophyPreset(
                id = "drained_by_unspoken_expectations",
                theme = themes[4],
                title = "Drained by Unspoken Expectations",
                points =
                    listOf(
                        "You are giving energy to others with secret expectations of return. Failing to set limits breeds resentment and steals your focus.",
                        "You hope people will notice your effort and match it. But unspoken expectations only create mental drama when others break your hidden rules.",
                        "Give freely without expecting a return, or set a clear boundary up front. Honest limits protect your energy and build healthier relationships.",
                        "Only offer what you can give without keeping a secret score, whether you act out of care, duty, or an honest agreement.",
                    ),
            ),
            PhilosophyPreset(
                id = "strained_by_assumptions",
                theme = themes[4],
                title = "Strained by Assumptions",
                points =
                    listOf(
                        "You are making up stories about other people's motives. This turns unknown situations into tension and drains your peace.",
                        "Take people exactly as they are today, instead of holding them to the imaginary ideal you wish they were.",
                        "Own your state of mind before you speak. Take a breath so you respond with intention, not raw frustration.",
                        "Replace mind-reading with honest check-ins. If someone goes quiet, ask them directly rather than guessing their motives.",
                    ),
            ),
        )
}
