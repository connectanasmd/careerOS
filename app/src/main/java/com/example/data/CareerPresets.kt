package com.example.data

object CareerPresets {

    val discoverStarterPrompts = listOf(
        "Just finished Class 10, enjoy math & sci-fi robotics, confused about MPC vs CS streams",
        "2nd year CSE in Hyderabad, I like Python and cricket stats, hate CSS",
        "3rd year ECE in Pune, love embedded C++, sensors & autonomous drones",
        "1st year B.Tech in Bengaluru, enjoy clean UI design, Figma & AI products",
        "Final year IT in Chennai, good at SQL & Excel, want fintech analytics"
    )

    fun freshStudentState(): CareerState = CareerState(
        personaMode = PersonaMode.FRESH,
        studentName = "Student Explorer",
        collegeContext = "Class 10 – College • Exploring Career Paths",
        rawInterestsInput = "",
        targetRole = "Undecided",
        roleTagline = "Run Discover AI to synthesize your custom VeloCareer blueprint",
        claritySummary = "Tell VeloCareer your class or college year, favorite subjects, and what you dislike. Gemini will generate your custom Target Role or Stream, 4-step Roadmap, micro-skills, portfolio projects, hackathons, and matching internships in one tap.",
        roadmap = listOf(
            RoadmapNode(
                id = "fresh_step_1",
                stepNumber = 1,
                title = "Discover Your Career Vector",
                description = "Share your raw interests & disliked topics in Discover to lock in a high-fit Target Role.",
                eta = "2 mins",
                status = RoadmapStatus.ACTIVE,
                linkedModule = CareerModule.DISCOVER
            ),
            RoadmapNode(
                id = "fresh_step_2",
                stepNumber = 2,
                title = "Master Core Micro-Skills",
                description = "Complete bite-sized skill modules and pass quick AI readiness checks.",
                eta = "Week 1-2",
                status = RoadmapStatus.LOCKED,
                linkedModule = CareerModule.LEARN
            ),
            RoadmapNode(
                id = "fresh_step_3",
                stepNumber = 3,
                title = "Ship Proof-of-Work Projects",
                description = "Build 2 tailored portfolio projects that auto-write your resume impact bullets.",
                eta = "Week 3-5",
                status = RoadmapStatus.LOCKED,
                linkedModule = CareerModule.BUILD
            ),
            RoadmapNode(
                id = "fresh_step_4",
                stepNumber = 4,
                title = "Compete & Apply with Confidence",
                description = "Enter curated hackathons and apply to matched internships with AI interview prep.",
                eta = "Week 6+",
                status = RoadmapStatus.LOCKED,
                linkedModule = CareerModule.INTERNSHIPS
            )
        ),
        skills = listOf(
            SkillModule(
                id = "fresh_skill_git",
                name = "Git & GitHub Workflow",
                category = "Core Engineering",
                summary = "Master branching, clean commits, pull requests, and README storytelling so every recruiter can verify your work.",
                keyTakeaways = listOf(
                    "Use feature branches and atomic commits with clear verbs",
                    "Write problem-architecture-metrics READMEs for every repo",
                    "Pin top 3 proof-of-work repositories on your GitHub profile"
                ),
                estimatedMinutes = 25,
                quizQuestion = "What makes a GitHub repository stand out fastest to an engineering recruiter?",
                quizOptions = listOf(
                    "Uploading zipped folders once a semester",
                    "A crisp README with architecture diagram, metrics & live demo link",
                    "Having 50 forked tutorial repos with no commits",
                    "Keeping all code private with no description"
                ),
                correctOptionIndex = 1,
                quizExplanation = "Recruiters spend ~20 seconds scanning a repo—clear READMEs with impact metrics and architecture proof convert best.",
                learned = false,
                linkedResumeBullet = "Adopted structured Git feature-branch workflows and technical documentation across portfolio repositories."
            )
        ),
        projects = emptyList(),
        opportunities = listOf(
            OpportunityItem(
                id = "fresh_opp_sih",
                title = "Smart India Hackathon (SIH)",
                organizer = "Ministry of Education & AICTE",
                category = "Hackathon",
                locationMode = "Pan-India • Hybrid",
                deadline = "Aug–Sep Cycle",
                perks = "₹1,00,000+ prize pool & national recognition",
                tags = listOf("Team of 6", "Real Govt Problem Statements", "Beginner Friendly"),
                actionHint = "Pick a software or hardware problem statement after locking your Target Role."
            ),
            OpportunityItem(
                id = "fresh_opp_gsoc",
                title = "Google Summer of Code",
                organizer = "Google Open Source",
                category = "Open Source",
                locationMode = "Remote • Global",
                deadline = "March Proposal Window",
                perks = "$1,500–$3,000 stipend + mentorship",
                tags = listOf("Open Source", "Python/Kotlin/JS", "Global"),
                actionHint = "Start by fixing 2 'good-first-issue' PRs in a participating org."
            )
        ),
        internships = emptyList(),
        identity = ProfessionalIdentity(
            fullName = "Student Explorer",
            collegeLine = "Student Builder • VeloCareer Onboarding",
            linkedInHeadline = "Student Explorer | Mapping Streams & Proof-of-Work via VeloCareer",
            gitHubBio = "Student builder exploring streams, software, data, and real-world projects.",
            summary = "Motivated student transitioning from career exploration to focused execution. Complete skills in Learn or ship projects in Build to auto-populate verified achievements here.",
            resumeSkills = emptyList(),
            resumeBullets = emptyList()
        ),
        agentMessages = listOf(
            AgentMessage(
                id = "fresh_welcome",
                isUser = false,
                text = "Welcome to VeloCareer! I'm synced with all 7 modules. Start in Discover with your raw interests—or tell me what you're studying and I'll guide your next move."
            )
        )
    )

    fun demoAaravState(): CareerState = CareerState(
        personaMode = PersonaMode.DEMO_AARAV,
        studentName = "Aarav Verma",
        collegeContext = "2nd Year CSE • IIIT Hyderabad",
        rawInterestsInput = "2nd year CSE in Hyderabad, I like Python and cricket stats, hate CSS",
        targetRole = "Sports Data & Backend Engineer",
        roleTagline = "Python pipelines, live sports analytics & high-throughput APIs (zero CSS required)",
        claritySummary = "Your love for Python and cricket statistics pairs naturally with backend data engineering and real-time analytics APIs—letting you skip frontend CSS completely while building high-impact systems for sports tech, fintech, and AI teams.",
        roadmap = listOf(
            RoadmapNode(
                id = "aarav_step_1",
                stepNumber = 1,
                title = "Python Data & Pandas Foundations",
                description = "Manipulate ball-by-ball cricket datasets, clean noisy JSON feeds, and compute player impact metrics.",
                eta = "Completed",
                status = RoadmapStatus.COMPLETED,
                linkedModule = CareerModule.LEARN
            ),
            RoadmapNode(
                id = "aarav_step_2",
                stepNumber = 2,
                title = "FastAPI & PostgreSQL Analytics APIs",
                description = "Build typed REST endpoints with Pydantic validation, caching, and sub-50ms query responses.",
                eta = "Week 2 • Active",
                status = RoadmapStatus.ACTIVE,
                linkedModule = CareerModule.LEARN
            ),
            RoadmapNode(
                id = "aarav_step_3",
                stepNumber = 3,
                title = "Ship IPL Telemetry Engine",
                description = "Deploy a live ball-by-ball win-probability & player momentum engine with automated tests.",
                eta = "Week 3-4",
                status = RoadmapStatus.LOCKED,
                linkedModule = CareerModule.BUILD
            ),
            RoadmapNode(
                id = "aarav_step_4",
                stepNumber = 4,
                title = "Crack Backend & Data Internships",
                description = "Target high-match internships in Hyderabad/Bengaluru with verified API benchmarks.",
                eta = "Week 5+",
                status = RoadmapStatus.LOCKED,
                linkedModule = CareerModule.INTERNSHIPS
            )
        ),
        skills = listOf(
            SkillModule(
                id = "skill_python_pandas",
                name = "Python & Pandas Vectorization",
                category = "Data Engineering",
                summary = "Process 100k+ ball-by-ball cricket records using vectorized Pandas & NumPy operations instead of slow Python loops.",
                keyTakeaways = listOf(
                    "Use groupby + agg pipelines for striker/bowler matchup matrices",
                    "Avoid iterrows(); prefer vectorized boolean masks and .eval()",
                    "Export clean Parquet snapshots for 10x faster analytical reads"
                ),
                estimatedMinutes = 25,
                quizQuestion = "Why is Pandas vectorization preferred over iterrows() for large sports telemetry datasets?",
                quizOptions = listOf(
                    "It delegates loops to optimized C/NumPy arrays, running 10x–100x faster",
                    "It automatically converts Python code into CSS stylesheets",
                    "It disables memory allocation entirely",
                    "It only works on datasets under 50 rows"
                ),
                correctOptionIndex = 0,
                quizExplanation = "Vectorized operations execute over contiguous NumPy memory buffers in C, avoiding per-row Python interpreter overhead.",
                learned = true,
                linkedResumeBullet = "Engineered vectorized Python & Pandas ETL pipelines processing 250k+ ball-by-ball cricket records."
            ),
            SkillModule(
                id = "skill_fastapi",
                name = "FastAPI & Async REST Design",
                category = "Backend Systems",
                summary = "Design self-documenting, type-safe APIs with FastAPI, Pydantic v2 schemas, and async database pooling.",
                keyTakeaways = listOf(
                    "Validate query params and response models with Pydantic v2",
                    "Use async def endpoints for non-blocking I/O and Redis caching",
                    "Generate automatic OpenAPI docs for instant frontend/mobile integration"
                ),
                estimatedMinutes = 35,
                quizQuestion = "When should you use `async def` vs `def` for a FastAPI route handler?",
                quizOptions = listOf(
                    "Use async def when awaiting non-blocking async I/O like httpx or asyncpg",
                    "Always use async def even for heavy synchronous CPU math loops",
                    "FastAPI does not support async route handlers",
                    "def is deprecated in Python 3"
                ),
                correctOptionIndex = 0,
                quizExplanation = "Async handlers shine for non-blocking network/DB awaits; CPU-bound or blocking sync calls would stall the event loop.",
                learned = false,
                linkedResumeBullet = "Architected async FastAPI microservices with Pydantic validation and sub-45ms p95 endpoint latency."
            ),
            SkillModule(
                id = "skill_sql_indexing",
                name = "PostgreSQL & Query Indexing",
                category = "Databases",
                summary = "Model relational match events and eliminate full-table scans using composite B-Tree indexes and EXPLAIN ANALYZE.",
                keyTakeaways = listOf(
                    "Index high-cardinality filter columns like (season_id, batter_id)",
                    "Inspect query plans with EXPLAIN ANALYZE before optimizing blindly",
                    "Use materialized views for expensive tournament leaderboards"
                ),
                estimatedMinutes = 30,
                quizQuestion = "Which PostgreSQL command reveals actual execution time and whether an index scan was used?",
                quizOptions = listOf(
                    "SELECT VERSION()",
                    "EXPLAIN ANALYZE",
                    "TRUNCATE TABLE",
                    "DROP INDEX"
                ),
                correctOptionIndex = 1,
                quizExplanation = "EXPLAIN ANALYZE executes the query and prints real node timings, row estimates, and Index vs Sequential scans.",
                learned = false,
                linkedResumeBullet = "Optimized PostgreSQL leaderboard queries using composite B-Tree indexes and materialized views, cutting read latency by 68%."
            )
        ),
        projects = listOf(
            PortfolioProject(
                id = "proj_ipl_api",
                title = "CricPulse: Live Ball-by-Ball Telemetry API",
                difficulty = "Intermediate",
                description = "A FastAPI + PostgreSQL backend ingesting historical IPL/T20 ball-by-ball JSON data and serving real-time phase splits, strike-rate momentum, and matchup predictions.",
                techStack = listOf("Python", "FastAPI", "PostgreSQL", "Pandas", "Docker"),
                checklist = listOf(
                    "Ingest 10+ seasons of ball-by-ball CSV/JSON into normalized Postgres tables",
                    "Expose /players/{id}/splits and /matchup endpoints with OpenAPI docs",
                    "Add Redis or in-memory TTL cache + pytest endpoint benchmarks"
                ),
                completedSteps = listOf(true, false, false),
                resumeBullet = "Built CricPulse, a FastAPI & PostgreSQL sports analytics engine serving 1,200+ req/min with sub-40ms p95 latency across 240k+ match deliveries.",
                repoUrl = "https://github.com/aarav-verma/cricpulse-api",
                completed = false
            ),
            PortfolioProject(
                id = "proj_fantasy_cli",
                title = "MatchDay Expected-Value CLI Optimizer",
                difficulty = "Starter-Plus",
                description = "A pure-Python constraint optimizer using linear programming (PuLP) and rolling player form to assemble optimal T20 fantasy lineups from CLI—no CSS needed.",
                techStack = listOf("Python", "Pandas", "PuLP", "Pytest"),
                checklist = listOf(
                    "Compute rolling 5-match venue-adjusted player form scores",
                    "Solve 11-player credit & role constraints under 200ms with PuLP",
                    "Publish clean CLI report & unit tests on GitHub"
                ),
                completedSteps = listOf(false, false, false),
                resumeBullet = "Developed a constraint-based T20 lineup optimizer in Python & PuLP evaluating 10,000+ combinations in <180ms with 94% pytest coverage.",
                repoUrl = "",
                completed = false
            )
        ),
        opportunities = listOf(
            OpportunityItem(
                id = "opp_hyd_hack",
                title = "Megathon Hyderabad (IIIT-H)",
                organizer = "E-Cell IIIT Hyderabad",
                category = "Hackathon",
                locationMode = "Hyderabad • On-Campus",
                deadline = "14 Days Left",
                perks = "₹2,50,000 prize pool + Qualifiers for startup grants",
                tags = listOf("Hyderabad", "Backend/AI", "24-Hr Sprint"),
                bookmarked = true,
                actionHint = "Pitch CricPulse's real-time sports analytics engine in the Data/AI track."
            ),
            OpportunityItem(
                id = "opp_sih_data",
                title = "Smart India Hackathon — Data Track",
                organizer = "AICTE & Ministry of Youth Affairs & Sports",
                category = "Hackathon",
                locationMode = "Pan-India • Hybrid",
                deadline = "22 Days Left",
                perks = "₹1,00,000 award + National Sports Authority showcase",
                tags = listOf("Sports Analytics", "Python", "National"),
                actionHint = "Ideal fit for Sports Performance Telemetry problem statements."
            ),
            OpportunityItem(
                id = "opp_pandas_os",
                title = "Cricsheet & Open Sports Data OSS",
                organizer = "Open Source Community",
                category = "Open Source",
                locationMode = "Remote • Global",
                deadline = "Rolling Contributions",
                perks = "Verified OSS contributor badge + maintainer references",
                tags = listOf("Python", "Open Data", "GitHub"),
                actionHint = "Submit a Python parser PR for T20 tournament schema validation."
            )
        ),
        internships = listOf(
            InternshipRole(
                id = "job_dream11",
                roleTitle = "Backend & Data Engineering Intern",
                company = "DreamSports / FanCode Lab",
                location = "Mumbai / Hybrid",
                stipend = "₹45,000 / mo",
                requiredSkills = listOf("Python & Pandas Vectorization", "FastAPI & Async REST Design", "PostgreSQL & Query Indexing"),
                focusDomain = "Sports Telemetry & High-Concurrency APIs"
            ),
            InternshipRole(
                id = "job_zepto",
                roleTitle = "Python Data Pipeline Intern",
                company = "Zepto Core Analytics",
                location = "Bengaluru / Hyderabad",
                stipend = "₹40,000 / mo",
                requiredSkills = listOf("Python & Pandas Vectorization", "PostgreSQL & Query Indexing", "Docker"),
                focusDomain = "Real-time Marketplace Event Streams"
            ),
            InternshipRole(
                id = "job_razorpay",
                roleTitle = "Backend API Engineering Intern",
                company = "Razorpay Early Careers",
                location = "Bengaluru",
                stipend = "₹50,000 / mo",
                requiredSkills = listOf("FastAPI & Async REST Design", "PostgreSQL & Query Indexing", "Git & System Design"),
                focusDomain = "Low-Latency Payment Services"
            )
        ),
        identity = ProfessionalIdentity(
            fullName = "Aarav Verma",
            collegeLine = "B.Tech CSE (2nd Year) • IIIT Hyderabad",
            linkedInHeadline = "2nd Yr CSE @ IIIT-H | Aspiring Sports Data & Backend Engineer | Python & Pandas",
            gitHubBio = "CSE undergrad @ IIIT Hyderabad building Python data pipelines & sports telemetry APIs.",
            summary = "2nd-year Computer Science student focused on high-throughput Python backends, PostgreSQL query optimization, and sports analytics systems.",
            resumeSkills = listOf("Python", "Pandas", "NumPy", "Git"),
            resumeBullets = listOf(
                "Engineered vectorized Python & Pandas ETL pipelines processing 250k+ ball-by-ball cricket records."
            )
        ),
        agentMessages = listOf(
            AgentMessage(
                id = "aarav_intro",
                isUser = false,
                text = "Hey Aarav! You're at 43% readiness for Sports Data & Backend Engineer. Your next highest-leverage move is completing 'FastAPI & Async REST Design' in Learn or finishing CricPulse in Build—tell me whenever you complete something and I'll update your OS automatically."
            )
        )
    )
}
