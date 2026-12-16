if(ANDROID)
    add_library(gm8runner SHARED cli.h cli.cpp main.cpp)
else()
    add_executable(gm8runner cli.h cli.cpp main.cpp)
endif()

if(APPLE)
    set_target_properties(gm8runner PROPERTIES
        MACOSX_BUNDLE TRUE
        MACOSX_BUNDLE_INFO_PLIST "${CMAKE_SOURCE_DIR}/packaging/macos/Info.plist.in"
        MACOSX_BUNDLE_BUNDLE_NAME "gm8runner"
        MACOSX_BUNDLE_GUI_IDENTIFIER "dev.gm8runner.app"
        MACOSX_BUNDLE_BUNDLE_VERSION "${PROJECT_VERSION}"
        MACOSX_BUNDLE_SHORT_VERSION_STRING "${PROJECT_VERSION}"
    )
endif()

target_include_directories(gm8runner PRIVATE ${CMAKE_SOURCE_DIR}/src)
target_link_libraries(gm8runner
    PRIVATE
        gm_base
        gm_platform
        gm_loader
        gm_gml
        gm_graphics
        gm_audio
        gm_runtime
        SDL3::SDL3
)

if(EMSCRIPTEN)
    set_target_properties(gm8runner PROPERTIES SUFFIX ".html")
    set_property(TARGET gm8runner APPEND PROPERTY LINK_DEPENDS
        "${CMAKE_SOURCE_DIR}/web/shell.html"
        "${CMAKE_SOURCE_DIR}/web/gm8runner_web.js"
    )

    target_link_options(gm8runner PRIVATE
        "-sUSE_WEBGL2=1"
        "-sMIN_WEBGL_VERSION=2"
        "-sMAX_WEBGL_VERSION=2"
        "-sASYNCIFY=1"
        "-sASYNCIFY_STACK_SIZE=131072"
        "-sALLOW_MEMORY_GROWTH=1"
        # Nested GML calls and native extension handlers share the C++ stack.
        "-sSTACK_SIZE=4194304"
        "-sINITIAL_MEMORY=134217728"
        "-sMAXIMUM_MEMORY=2147483648"
        "-sFORCE_FILESYSTEM=1"
        "-lidbfs.js"
        "-sEXPORTED_FUNCTIONS=_main,_gm8runner_web_launch,_gm8runner_web_stop,_gm8runner_web_set_touch_overlay,_gm8runner_web_set_touch_edit_mode,_gm8runner_web_is_touch_editing,_gm8runner_web_set_muted"
        "-sEXPORTED_RUNTIME_METHODS=FS,IDBFS,ccall,cwrap,UTF8ToString,stringToNewUTF8,HEAPU8"
        "--shell-file" "${CMAKE_SOURCE_DIR}/web/shell.html"
    )

    add_custom_command(TARGET gm8runner POST_BUILD
        COMMAND ${CMAKE_COMMAND} -E copy_if_different
            "${CMAKE_SOURCE_DIR}/web/gm8runner_web.js"
            "$<TARGET_FILE_DIR:gm8runner>/gm8runner_web.js"
        COMMAND ${CMAKE_COMMAND} -E copy_if_different
            "${CMAKE_SOURCE_DIR}/web/gm8runner_web.css"
            "$<TARGET_FILE_DIR:gm8runner>/gm8runner_web.css"
        COMMENT "Copying WebAssembly frontend assets alongside gm8runner.html"
    )
endif()

if(NOT EMSCRIPTEN AND NOT ANDROID)
    install(TARGETS gm8runner BUNDLE DESTINATION . RUNTIME DESTINATION bin)
endif()

gm8runner_apply_warnings(gm8runner)
