package com.tssc.backend.seeder;

import java.util.ArrayList;
import java.util.List;

final class CampusDemoCatalog {
    static final String DATASET = "SVVV_CAMPUS_TEST";
    static final String UNIVERSITY = "Shri Vaishnav Vidyapeeth Vishwavidyalaya";
    static final String SVIIT = "Shri Vaishnav Institute of Information Technology";
    static final String SVITS = "Shri Vaishnav Institute of Technology and Science";
    static final String SVITT = "Shri Vaishnav Institute of Textile Technology";
    static final String CSE_PAGE = "https://www.svvv.edu.in/cse";
    static final String SVIIT_PAGE = "https://www.svvv.edu.in/sviit";
    static final String DAIS_PAGE = "https://www.svvv.edu.in/dais-ds";
    static final String CIVIL_PAGE = "https://www.svvv.edu.in/civil";
    static final String ME_PAGE = "https://www.svvv.edu.in/me";
    static final String EEE_PAGE = "https://www.svvv.edu.in/eee";
    static final String SVITT_PAGE = "https://www.svvv.edu.in/svitt";
    static final String SCHEME_CSE_S1 = "https://svvv.edu.in/assets/pdf/Institute/Syllabus-Computer-Science-Engineering/Scheme%20B.Tech-CSE_IT-I_Semester%202025-26_23.07.2024.pdf";
    static final String SCHEME_CSE_S2 = "https://svvv.edu.in/assets/pdf/Institute/Syllabus-Computer-Science-Engineering/Scheme%20B.Tech-CSE_IT-II_Semester%202025-26_23.07.2024.pdf";
    static final String SCHEME_CSE_S3 = "https://svvv.edu.in/assets/pdf/Institute/Syllabus-Computer-Science-Engineering/Scheme%20B.Tech_M.Tech%20Sem%203%202025-29_21.07.2026.pdf";
    static final String SCHEME_CSE_S4 = "https://svvv.edu.in/assets/pdf/Institute/Syllabus-Computer-Science-Engineering/Scheme%20B.Tech_M.Tech%20Sem%204%202025-29_21.07.2026.pdf";
    static final String SCHEME_CSE_S5 = "https://svvv.edu.in/assets/pdf/Institute/Syllabus-Computer-Science-Engineering/Scheme%20B.Tech_M.Tech%20Sem%205%202025-29_21.07.2026.pdf";
    static final String SCHEME_CSE_S6 = "https://svvv.edu.in/assets/pdf/Institute/Syllabus-Computer-Science-Engineering/Scheme%20B.Tech_M.Tech%20Sem%206%202025-29_21.07.2026.pdf";
    static final String SCHEME_CSE_S7 = "https://svvv.edu.in/assets/pdf/Institute/Syllabus-Computer-Science-Engineering/Scheme%20B.Tech_M.Tech%20Sem%207%202025-29_21.07.2026.pdf";
    static final String SCHEME_CSE_S8 = "https://svvv.edu.in/assets/pdf/Institute/Syllabus-Computer-Science-Engineering/Scheme%20B.Tech_M.Tech%20Sem%208%202025-29_21.07.2026.pdf";
    static final String SCHEME_DAIS_S1 = "https://svvv.edu.in/assets/pdf/Institute/Syllabus-Computer-Science-Engineering/Master%20Scheme-SVIIT-CSE-BTech(AI-DS-IBM)(WoS)%2025-29_I%20Sem.pdf";
    static final String SCHEME_DAIS_S2 = "https://svvv.edu.in/assets/pdf/Institute/Syllabus-Computer-Science-Engineering/Master%20Scheme-SVIIT-CSE-BTech(DS-IBM)(WoS)%2025-29_II%20Sem_23-dec-2025_26.12.2025.pdf";
    static final String SCHEME_DAIS_S3 = "https://svvv.edu.in/assets/pdf/Institute/Syllabus-Computer-Science-Engineering/Scheme%20B.Tech%20IBM%20-%20%203%20AI_DS(IBM)_25-29.pdf";
    static final String SCHEME_DAIS_S4 = "https://svvv.edu.in/assets/pdf/Institute/Syllabus-Computer-Science-Engineering/Scheme%20B.Tech%20IBM%20-%20%204%20AI_DS(IBM)_25-29.pdf";
    static final String SCHEME_DAIS_S5 = "https://svvv.edu.in/assets/pdf/Institute/Syllabus-Computer-Science-Engineering/Scheme%20B.Tech%20IBM%20-%20%205%20AI_DS(IBM)_25-29.pdf";
    static final String SCHEME_DAIS_S6 = "https://svvv.edu.in/assets/pdf/Institute/Syllabus-Computer-Science-Engineering/Scheme%20B.Tech%20IBM%20-%20%206%20AI_DS(IBM)_25-29.pdf";
    static final String[] COHORTS = {"2022-26", "2023-27", "2024-28", "2025-29"};
    static final int[] ADMISSION_YEARS = {2022, 2023, 2024, 2025};

    record InstituteSpec(String key, String name, String source) {}
    record DepartmentSpec(String key, String instituteKey, String name, String source) {}
    record ProgramSpec(String key, String departmentKey, String name, String source, boolean verified) {}
    record CourseSpec(String code, String name, String source, String category, String verification, boolean lab) {}
    record FacultySpec(String departmentKey, List<String> names) {}

    private CampusDemoCatalog() {}

    static List<InstituteSpec> institutes() {
        return List.of(
                new InstituteSpec("sviit", SVIIT, SVIIT_PAGE),
                new InstituteSpec("svits", SVITS, "https://www.svvv.edu.in/svits"),
                new InstituteSpec("svitt", SVITT, SVITT_PAGE));
    }

    static List<DepartmentSpec> departments() {
        return List.of(
                new DepartmentSpec("cse", "sviit", "Computer Science and Engineering", CSE_PAGE),
                new DepartmentSpec("it", "sviit", "Information Technology", SVIIT_PAGE),
                new DepartmentSpec("ai-ds", "sviit", "Artificial Intelligence and Data Science", DAIS_PAGE),
                new DepartmentSpec("civil", "svits", "Civil Engineering", CIVIL_PAGE),
                new DepartmentSpec("mechanical", "svits", "Mechanical Engineering", ME_PAGE),
                new DepartmentSpec("eee", "svits", "Electrical and Electronics Engineering", EEE_PAGE),
                new DepartmentSpec("textile", "svitt", "Textile Engineering / Textile Technology", SVITT_PAGE));
    }

    static List<ProgramSpec> programs() {
        return List.of(
                new ProgramSpec("cse", "cse", "B.Tech. Computer Science and Engineering", CSE_PAGE, true),
                new ProgramSpec("csbs", "cse", "B.Tech. Computer Science and Business Systems (in association with TCS)", CSE_PAGE, true),
                new ProgramSpec("quantum", "cse", "B.Tech. Computer Science Engineering with specialization in Quantum Computing (IBM)", CSE_PAGE, true),
                new ProgramSpec("genai", "cse", "B.Tech. Computer Science Engineering with specialization in Generative AI (IBM)", CSE_PAGE, true),
                new ProgramSpec("it", "it", "B.Tech. Information Technology", SVIIT_PAGE, true),
                new ProgramSpec("dais-ds", "ai-ds", "B.Tech. Computer Science and Engineering with Specialization in Data Science (IBM)", DAIS_PAGE, true),
                new ProgramSpec("dais-ai", "ai-ds", "B.Tech. Computer Science and Engineering with Specialization in Artificial Intelligence (IBM)", DAIS_PAGE, true),
                new ProgramSpec("dais-enterprise", "ai-ds", "B.Tech. Computer Science and Engineering with Specialization in Enterprise System (Red Hat)", DAIS_PAGE, true),
                new ProgramSpec("dais-mobile", "ai-ds", "B.Tech. Computer Science and Engineering with Specialization in AI Powered Mobile Applications (Apple Authorized Training Center)", DAIS_PAGE, true),
                new ProgramSpec("dais-aiml", "ai-ds", "B.Tech. Computer Science and Engineering with Specialization in Artificial Intelligence and Machine Learning (Microsoft Technologies Pvt. Ltd.)", DAIS_PAGE, true),
                new ProgramSpec("civil", "civil", "B.Tech. Civil Engineering", CIVIL_PAGE, true),
                new ProgramSpec("mechanical", "mechanical", "B.Tech. Mechanical Engineering", ME_PAGE, true),
                new ProgramSpec("eee", "eee", "B.Tech. Electrical and Electronics Engineering", EEE_PAGE, true),
                new ProgramSpec("textile", "textile", "B.Tech. Textile Engineering / Textile Technology", SVITT_PAGE, true));
    }

    static List<FacultySpec> faculty() {
        return List.of(
                new FacultySpec("cse", List.of("Aarav Sharma", "Ananya Iyer", "Rohan Mehta", "Ishita Nair", "Kabir Verma", "Meera Kulkarni", "Aditya Rao", "Saanvi Desai", "Arjun Patel", "Kavya Menon", "Vivaan Shah", "Diya Joshi")),
                new FacultySpec("it", List.of("Rahul Sharma", "Pooja Verma", "Amit Singh", "Nisha Rao", "Karan Mehta", "Riya Kulkarni", "Dev Patel", "Tara Nair")),
                new FacultySpec("ai-ds", List.of("Vihaan Kapoor", "Anika Desai", "Reyansh Shah", "Myra Joshi", "Arnav Kulkarni", "Sara Iyer", "Dhruv Mehta", "Ira Patel", "Neil Verma")),
                new FacultySpec("civil", List.of("Siddharth Rao", "Aditi Sharma", "Manav Joshi", "Ritika Patel", "Yash Mehta", "Tanishka Shah", "Omkar Nair", "Prisha Verma")),
                new FacultySpec("mechanical", List.of("Kunal Desai", "Sneha Iyer", "Harsh Vora", "Mihika Rao", "Parth Shah", "Avni Kulkarni", "Nikhil Mehta", "Ayesha Patel")),
                new FacultySpec("eee", List.of("Rudra Sharma", "Tanvi Joshi", "Samar Verma", "Kiara Nair", "Atharv Patel", "Manya Shah", "Rishabh Rao", "Palak Mehta")),
                new FacultySpec("textile", List.of("Sahil Gupta", "Esha Desai", "Ayan Kulkarni", "Navya Iyer", "Krish Patel", "Vanya Shah", "Darsh Mehta")));
    }

    static List<CourseSpec> cseItSemester(int semester) {
        return switch (semester) {
            case 1 -> List.of(
                    official("BTCSH102", "Statistics, Probability and Calculus", SCHEME_CSE_S1, "FOUNDATION"),
                    official("BTEC104", "Digital Logic & Circuit Design", SCHEME_CSE_S1, "CORE"),
                    official("BTCS101M", "Introduction to Computer Science and Engineering", SCHEME_CSE_S1, "CORE"),
                    official("BTCS102M", "Introduction to Design Thinking", SCHEME_CSE_S1, "CORE"),
                    official("BTCS103M", "Computer System Organization", SCHEME_CSE_S1, "CORE"),
                    official("BTCS107M", "Program development using C", SCHEME_CSE_S1, "CORE"),
                    officialLab("BTCS101M(P)", "Introduction to Computer Science and Engineering Lab", SCHEME_CSE_S1));
            case 2 -> List.of(
                    official("BTCSH107", "Linear Algebra", SCHEME_CSE_S2, "FOUNDATION"),
                    official("HUCS101", "Communcation Skills", SCHEME_CSE_S2, "FOUNDATION"),
                    official("BTPH101", "Applied Physics", SCHEME_CSE_S2, "CORE"),
                    official("BTCS202M", "Object Oriented Programming with C++", SCHEME_CSE_S2, "CORE"),
                    official("BTIT201M", "Data Communication", SCHEME_CSE_S2, "CORE"),
                    official("BTIT208M", "Unix Programming", SCHEME_CSE_S2, "CORE"));
            case 3 -> List.of(
                    official("BTCS301N", "Discrete Structures", SCHEME_CSE_S3, "CORE"),
                    official("BTCS306M", "Fundamentals of Data Structures", SCHEME_CSE_S3, "CORE"),
                    official("BTCS307M", "Principles of Operating Systems", SCHEME_CSE_S3, "CORE"),
                    official("BTCS402N", "Software Engineering and Project Management", SCHEME_CSE_S3, "CORE"),
                    official("BTIT301N", "Computer Networks", SCHEME_CSE_S3, "CORE"),
                    official("BTCS310", "Modern Web Development", SCHEME_CSE_S3, "CORE"),
                    officialOption("BTDSE320", "Python Programming", SCHEME_CSE_S3),
                    officialOption("BTDSE322M", "Principle of Programming Language", SCHEME_CSE_S3),
                    officialOption("BTDSE323", "Go Lang", SCHEME_CSE_S3));
            case 4 -> List.of(
                    official("CHES001", "Environmental Studies and Sustainability", SCHEME_CSE_S4, "CORE"),
                    official("BTCS401N", "Data Base Management Systems", SCHEME_CSE_S4, "CORE"),
                    official("BTCS302N", "Analysis & Design of Algorithms", SCHEME_CSE_S4, "CORE"),
                    official("BTIT410", "Java Full Stack I", SCHEME_CSE_S4, "CORE"),
                    officialOption("BTDSE420", "Introduction to Machine Learning", SCHEME_CSE_S4),
                    officialOption("BTDSE423M", "Information Storage & Management", SCHEME_CSE_S4),
                    officialOption("BTDSE421M", "Computer Graphics and Multimedia", SCHEME_CSE_S4));
            case 5 -> List.of(
                    official("BTCS501N", "Theory of Computation", SCHEME_CSE_S5, "CORE"),
                    official("BTCS502N", "Introduction to Artificial Intelligence", SCHEME_CSE_S5, "CORE"),
                    official("BTCS503M", "Network Security and Cryptography", SCHEME_CSE_S5, "CORE"),
                    official("BTIT411", "Java Full Stack II", SCHEME_CSE_S5, "CORE"),
                    official("BTIT508M", "No Sql and MongoDB", SCHEME_CSE_S5, "CORE"),
                    officialOption("BTDSE511M", "Image Processing", SCHEME_CSE_S5),
                    officialOption("BTDSE512N", "Software Testing and Quality Assurance", SCHEME_CSE_S5),
                    officialOption("BTDSE513N", "Next Generation Telecommunication Networks", SCHEME_CSE_S5));
            case 6 -> List.of(
                    official("BTCS611", "Compiler Design", SCHEME_CSE_S6, "CORE"),
                    official("BTCS602N", "Object Oriented Analysis and Design", SCHEME_CSE_S6, "CORE"),
                    official("BTCS710", "Deep Learning Foundations", SCHEME_CSE_S6, "CORE"),
                    official("BTCS603N", "Introduction to Cloud Computing", SCHEME_CSE_S6, "CORE"),
                    official("BTCS607N", "Minor Project", SCHEME_CSE_S6, "PROJECT"),
                    officialOption("BTDSE620", "TinyML & Edge AI", SCHEME_CSE_S6),
                    officialOption("BTDSE621", "Agentic AI & Multi-Agent Systems", SCHEME_CSE_S6),
                    officialOption("BTDSE622", "Blockchain & Distributed Systems", SCHEME_CSE_S6));
            case 7 -> List.of(
                    official("BBAI501", "Human Values and Professional Ethics", SCHEME_CSE_S7, "CORE"),
                    official("BTCS713", "Gen AI", SCHEME_CSE_S7, "CORE"),
                    official("BTCS711", "Introduction to Quantum Computing", SCHEME_CSE_S7, "CORE"),
                    official("BTCS712", "Cloud Competency Lab", SCHEME_CSE_S7, "CORE"),
                    official("BTCS705N", "Industrial Training", SCHEME_CSE_S7, "PRACTICAL"),
                    official("BTCS706N", "Project", SCHEME_CSE_S7, "PROJECT"),
                    officialOption("BTDSE720", "Reinforcement Learning", SCHEME_CSE_S7),
                    officialOption("BTDSE721", "Introduction to AR-VR", SCHEME_CSE_S7),
                    officialOption("BTDSE722", "Prompt Engineering and Fine-Tuning", SCHEME_CSE_S7));
            case 8 -> List.of(official("BTCS801N", "Internship/Project", SCHEME_CSE_S8, "PROJECT"));
            default -> List.of();
        };
    }

    static List<CourseSpec> daisDataScienceSemester(int semester) {
        return switch (semester) {
            case 1 -> List.of(
                    official("BTCSH102", "Statistics, Probability and Calculus", SCHEME_DAIS_S1, "FOUNDATION"),
                    official("BTPH101", "Applied Physics", SCHEME_DAIS_S1, "CORE"),
                    official("HUCS101", "Communcation Skills", SCHEME_DAIS_S1, "FOUNDATION"),
                    official("BTCS101M", "Introduction to Computer Science and Engineering", SCHEME_DAIS_S1, "CORE"),
                    official("BTCS103M", "Computer System Organization", SCHEME_DAIS_S1, "CORE"),
                    official("BTCS107M", "Program Development using C", SCHEME_DAIS_S1, "CORE"),
                    official("BTIBM105N", "Software Foundation and Programming", SCHEME_DAIS_S1, "CORE"));
            case 2 -> List.of(
                    official("BTCSH107", "Linear Algebra", SCHEME_DAIS_S2, "FOUNDATION"),
                    official("BTEC104", "Digital Logic & Circuit Design", SCHEME_DAIS_S2, "CORE"),
                    official("BTCS202M", "Object Oriented Programming with C++", SCHEME_DAIS_S2, "CORE"),
                    official("BTIT201M", "Data Communication", SCHEME_DAIS_S2, "CORE"),
                    official("BTIBM204N", "Data Visualization", SCHEME_DAIS_S2, "CORE"),
                    official("BTIT208M", "Unix Programming", SCHEME_DAIS_S2, "CORE"));
            case 3 -> List.of(
                    official("ML307", "Environmental Management and Sustainability", SCHEME_DAIS_S3, "CORE"),
                    official("BTCS306M", "Fundamentals of Data Structures", SCHEME_DAIS_S3, "CORE"),
                    official("BTCS307M", "Principles of Operating Systems", SCHEME_DAIS_S3, "CORE"),
                    official("BTCS402N", "Software Engineering and Project Management", SCHEME_DAIS_S3, "CORE"),
                    official("BTIT301N", "Computer Networks", SCHEME_DAIS_S3, "CORE"),
                    official("BTIBM321", "Cloud Fundamentals", SCHEME_DAIS_S3, "CORE"),
                    officialOption("BTDSE320", "Python Programming", SCHEME_DAIS_S3),
                    officialOption("BTDSE322M", "Principle of Programming Language", SCHEME_DAIS_S3),
                    officialOption("BTDSE323", "Go Lang", SCHEME_DAIS_S3));
            case 4 -> List.of(
                    official("BTCS301N", "Discrete Structures", SCHEME_DAIS_S4, "CORE"),
                    official("BTCS401N", "Data Base Management Systems", SCHEME_DAIS_S4, "CORE"),
                    official("BTCS302N", "Analysis & Design of Algorithms", SCHEME_DAIS_S4, "CORE"),
                    official("BTIT410", "Java Full Stack I", SCHEME_DAIS_S4, "CORE"),
                    officialOption("BTIBM421", "Rapid Application Development with AI", SCHEME_DAIS_S4),
                    officialOption("BTDSE423M", "Information Storage & Management", SCHEME_DAIS_S4),
                    officialOption("BTDSE421M", "Computer Graphics and Multimedia", SCHEME_DAIS_S4));
            case 5 -> List.of(
                    official("BTCS501N", "Theory of Computation", SCHEME_DAIS_S5, "CORE"),
                    official("BTIBM521", "Machine Learning using Watson Studio", SCHEME_DAIS_S5, "CORE"),
                    official("BTCS503M", "Network Security and Cryptography", SCHEME_DAIS_S5, "CORE"),
                    official("BTAIML511", "Python FullStack", SCHEME_DAIS_S5, "CORE"),
                    officialOption("BTDSE511M", "Image Processing", SCHEME_DAIS_S5),
                    officialOption("BTDSE512N", "Software Testing and Quality Assurance", SCHEME_DAIS_S5),
                    officialOption("BTDSE513N", "Next Generation Telecommunication Networks", SCHEME_DAIS_S5));
            case 6 -> List.of(
                    official("BTCS601N", "Compiler Design", SCHEME_DAIS_S6, "CORE"),
                    official("BTCS602N", "Object Oriented Analysis and Design", SCHEME_DAIS_S6, "CORE"),
                    official("BTCS710", "Deep Learning Foundations", SCHEME_DAIS_S6, "CORE"),
                    official("BTIBM621", "DevOps & Agile Development", SCHEME_DAIS_S6, "CORE"),
                    official("BTCS607N", "Minor Project", SCHEME_DAIS_S6, "PROJECT"),
                    officialOption("BTDSE620", "TinyML & Edge AI", SCHEME_DAIS_S6),
                    officialOption("BTDSE621", "Agentic AI & Multi-Agent Systems", SCHEME_DAIS_S6),
                    officialOption("BTDSE622", "Blockchain & Distributed Systems", SCHEME_DAIS_S6));
            default -> List.of();
        };
    }

    static List<CourseSpec> demoSemester(String programKey, int semester) {
        String program = programKey.toUpperCase().replaceAll("[^A-Z0-9]+", "");
        List<CourseSpec> courses = new ArrayList<>();
        courses.add(demo("DEMO-" + program + "-S" + semester + "-01", "DEMO ONLY: " + titleFor(programKey) + " Principles", "CORE", false));
        courses.add(demo("DEMO-" + program + "-S" + semester + "-02", "DEMO ONLY: " + titleFor(programKey) + " Applied Methods", "CORE", false));
        courses.add(demo("DEMO-" + program + "-S" + semester + "-03", "DEMO ONLY: " + titleFor(programKey) + " Design Studio", "CORE", false));
        courses.add(demo("DEMO-" + program + "-S" + semester + "-LAB", "DEMO ONLY: " + titleFor(programKey) + " Practical Laboratory", "PRACTICAL", true));
        return courses;
    }

    static CourseSpec practicalLab(String programKey, int semester) {
        String key = programKey.toUpperCase().replaceAll("[^A-Z0-9]+", "");
        return demo("DEMO-" + key + "-S" + semester + "-LAB",
                "DEMO ONLY: " + titleFor(programKey) + " Practical Laboratory", "PRACTICAL", true);
    }

    private static String titleFor(String key) {
        return switch (key) {
            case "cse" -> "Computer Science";
            case "csbs" -> "Computer Science and Business Systems";
            case "quantum" -> "Quantum Computing";
            case "genai" -> "Generative AI";
            case "it" -> "Information Technology";
            case "dais-ds" -> "Data Science";
            case "dais-ai" -> "Artificial Intelligence";
            case "dais-enterprise" -> "Enterprise Systems";
            case "dais-mobile" -> "AI Powered Mobile Applications";
            case "dais-aiml" -> "Artificial Intelligence and Machine Learning";
            case "civil" -> "Civil Engineering";
            case "mechanical" -> "Mechanical Engineering";
            case "eee" -> "Electrical and Electronics Engineering";
            case "textile" -> "Textile Engineering";
            default -> "Engineering";
        };
    }

    private static CourseSpec official(String code, String name, String source, String category) {
        return new CourseSpec(code, name, source, category, "PARTIALLY_VERIFIED", false);
    }

    private static CourseSpec officialLab(String code, String name, String source) {
        return new CourseSpec(code, name, source, "PRACTICAL", "PARTIALLY_VERIFIED", true);
    }

    private static CourseSpec officialOption(String code, String name, String source) {
        return new CourseSpec(code, name, source, "ELECTIVE_OPTION", "PARTIALLY_VERIFIED", false);
    }

    private static CourseSpec demo(String code, String name, String category, boolean lab) {
        return new CourseSpec(code, name, null, category, "DEMO_ONLY", lab);
    }
}
